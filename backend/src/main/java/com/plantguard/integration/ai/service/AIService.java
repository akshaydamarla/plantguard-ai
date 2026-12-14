package com.plantguard.integration.ai.service;

import com.plantguard.common.exception.AIServiceException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.incident.dto.CreateMitigationRequest;
import com.plantguard.incident.entity.Incident;
import com.plantguard.incident.entity.MitigationSource;
import com.plantguard.incident.repository.IncidentRepository;
import com.plantguard.incident.service.IncidentService;
import com.plantguard.integration.ai.AIServiceClient;
import com.plantguard.integration.ai.dto.FastApiExtractNotesRequest;
import com.plantguard.integration.ai.dto.FastApiExtractNotesResponse;
import com.plantguard.integration.ai.dto.FastApiPlaybookRequest;
import com.plantguard.integration.ai.dto.FastApiPlaybookResponse;
import com.plantguard.integration.ai.dto.IncidentPlaybookResponse;
import com.plantguard.integration.ai.dto.ShiftNoteExtractionResponse;
import com.plantguard.integration.ai.entity.IncidentAiPlaybook;
import com.plantguard.integration.ai.entity.ShiftNoteExtraction;
import com.plantguard.integration.ai.repository.IncidentAiPlaybookRepository;
import com.plantguard.integration.ai.repository.ShiftNoteExtractionRepository;
import com.plantguard.operations.shift.entity.ShiftNote;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import com.plantguard.operations.shift.repository.ShiftNoteRepository;
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.production.repository.ProductionOrderRepository;
import com.plantguard.risk.service.RiskAssessmentService;
import com.plantguard.workorder.entity.WorkOrder;
import com.plantguard.workorder.repository.WorkOrderRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrates AI shift-note extraction and advisory incident playbook generation
 * while keeping Spring Boot as the system of record.
 */
@Service
@Transactional(readOnly = true)
public class AIService {

    private final AIServiceClient aiServiceClient;
    private final ShiftNoteRepository shiftNoteRepository;
    private final ShiftNoteExtractionRepository shiftNoteExtractionRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentAiPlaybookRepository incidentAiPlaybookRepository;
    private final ProductionOrderRepository productionOrderRepository;
    private final WorkOrderRepository workOrderRepository;
    private final RiskAssessmentService riskAssessmentService;
    private final IncidentService incidentService;

    public AIService(
        AIServiceClient aiServiceClient,
        ShiftNoteRepository shiftNoteRepository,
        ShiftNoteExtractionRepository shiftNoteExtractionRepository,
        IncidentRepository incidentRepository,
        IncidentAiPlaybookRepository incidentAiPlaybookRepository,
        ProductionOrderRepository productionOrderRepository,
        WorkOrderRepository workOrderRepository,
        RiskAssessmentService riskAssessmentService,
        IncidentService incidentService
    ) {
        this.aiServiceClient = aiServiceClient;
        this.shiftNoteRepository = shiftNoteRepository;
        this.shiftNoteExtractionRepository = shiftNoteExtractionRepository;
        this.incidentRepository = incidentRepository;
        this.incidentAiPlaybookRepository = incidentAiPlaybookRepository;
        this.productionOrderRepository = productionOrderRepository;
        this.workOrderRepository = workOrderRepository;
        this.riskAssessmentService = riskAssessmentService;
        this.incidentService = incidentService;
    }

    /**
     * Workflow A: Extracts structured symptoms from an already-persisted shift note.
     * If FastAPI fails, the original shift note is preserved and marked {@code FAILED}.
     */
    @Transactional(noRollbackFor = AIServiceException.class)
    public ShiftNoteExtractionResponse extractShiftNote(UUID shiftNoteId) {
        ShiftNote note = shiftNoteRepository.findById(shiftNoteId)
            .orElseThrow(() -> new ResourceNotFoundException("Shift note not found with id: " + shiftNoteId));

        ShiftNoteExtraction existing = shiftNoteExtractionRepository.findByShiftNoteId(shiftNoteId).orElse(null);
        if (existing != null) {
            return ShiftNoteExtractionResponse.from(existing);
        }

        String lineRef = note.getProductionLine() != null
            ? note.getProductionLine().getId().toString()
            : note.getShift().getPlant().getId().toString();

        FastApiExtractNotesResponse aiResponse;
        try {
            aiResponse = aiServiceClient.extractNotes(new FastApiExtractNotesRequest(
                lineRef,
                note.getShift().getShiftCode(),
                note.getNoteText()
            ));
        } catch (AIServiceException ex) {
            note.setProcessingStatus(ShiftNoteProcessingStatus.FAILED);
            shiftNoteRepository.save(note);
            throw ex;
        }

        ShiftNoteExtraction saved = shiftNoteExtractionRepository.save(new ShiftNoteExtraction(
            note,
            aiResponse.asset().trim(),
            aiResponse.symptom().trim(),
            aiResponse.severity().trim(),
            Map.of(
                "asset", aiResponse.asset().trim(),
                "symptom", aiResponse.symptom().trim(),
                "severity", aiResponse.severity().trim()
            )
        ));

        note.setProcessingStatus(ShiftNoteProcessingStatus.PROCESSED);
        shiftNoteRepository.save(note);

        if (note.getProductionLine() != null) {
            riskAssessmentService.evaluateLineRisk(note.getProductionLine().getId());
        }

        return ShiftNoteExtractionResponse.from(saved);
    }

    /**
     * Workflow B: Generates and persists an advisory AI investigation playbook for an incident.
     * Suggested mitigations are persisted as {@code PENDING} and require manager approval.
     */
    @Transactional
    public IncidentPlaybookResponse generateIncidentPlaybook(UUID incidentId) {
        Incident incident = incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + incidentId));

        String asset = incident.getMachine() != null
            ? incident.getMachine().getName() + " (" + incident.getMachine().getCode() + ")"
            : incident.getProductionLine().getName() + " (" + incident.getProductionLine().getCode() + ")";

        String productionImpact = buildProductionImpact(incident);
        String maintenanceHistory = buildMaintenanceHistory(incident);

        FastApiPlaybookResponse aiResponse = aiServiceClient.generatePlaybook(new FastApiPlaybookRequest(
            incident.getId().toString(),
            asset,
            incident.getSeverity().name(),
            incident.getTitle() + ": " + incident.getDescription(),
            productionImpact,
            maintenanceHistory
        ));

        IncidentAiPlaybook saved = incidentAiPlaybookRepository.save(new IncidentAiPlaybook(
            incident,
            aiResponse.incident_summary().trim(),
            aiResponse.root_cause_hypotheses(),
            aiResponse.what_if_scenarios(),
            aiResponse.mitigation_actions(),
            aiResponse.expected_impact().trim()
        ));

        for (String actionText : aiResponse.mitigation_actions()) {
            if (actionText != null && !actionText.isBlank()) {
                String title = actionText.length() > 180 ? actionText.substring(0, 180) : actionText;
                incidentService.addMitigation(incident.getId(), new CreateMitigationRequest(
                    title.trim(),
                    actionText.trim(),
                    MitigationSource.AI_ADVISORY,
                    "AI_ADVISORY"
                ));
            }
        }

        return IncidentPlaybookResponse.from(saved);
    }

    public List<IncidentPlaybookResponse> getIncidentPlaybooks(UUID incidentId) {
        if (!incidentRepository.existsById(incidentId)) {
            throw new ResourceNotFoundException("Incident not found with id: " + incidentId);
        }
        return incidentAiPlaybookRepository.findByIncidentIdOrderByGeneratedAtDesc(incidentId).stream()
            .map(IncidentPlaybookResponse::from)
            .toList();
    }

    private String buildProductionImpact(Incident incident) {
        List<ProductionOrder> activeOrders = productionOrderRepository.findByProductionLineIdAndStatusInOrderByDueAtAsc(
            incident.getProductionLine().getId(),
            List.of(ProductionOrderStatus.RELEASED, ProductionOrderStatus.IN_PROGRESS, ProductionOrderStatus.ON_HOLD)
        );
        if (activeOrders.isEmpty()) {
            return "Line " + incident.getProductionLine().getCode() + " status=" + incident.getProductionLine().getStatus();
        }
        return activeOrders.stream()
            .map(o -> o.getOrderNumber() + " (" + o.getCompletedQuantity() + "/" + o.getPlannedQuantity()
                + ", value " + o.getOrderValueAmount() + " " + o.getCurrencyCode() + ")")
            .collect(Collectors.joining(", "));
    }

    private String buildMaintenanceHistory(Incident incident) {
        List<WorkOrder> orders = workOrderRepository.findByIncidentIdOrderByCreatedAtDesc(incident.getId());
        if (orders.isEmpty()) {
            return "No prior work orders recorded for this incident";
        }
        return orders.stream()
            .map(wo -> wo.getOrderCode() + " [" + wo.getStatus() + "]: " + wo.getTitle())
            .collect(Collectors.joining("; "));
    }
}
