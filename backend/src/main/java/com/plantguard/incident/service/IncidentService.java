package com.plantguard.incident.service;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.incident.dto.CreateIncidentRequest;
import com.plantguard.incident.dto.CreateMitigationRequest;
import com.plantguard.incident.dto.IncidentApprovalRequest;
import com.plantguard.incident.dto.IncidentHistoryResponse;
import com.plantguard.incident.dto.IncidentResponse;
import com.plantguard.incident.dto.MitigationActionResponse;
import com.plantguard.incident.dto.ResolveIncidentRequest;
import com.plantguard.incident.dto.TriageIncidentRequest;
import com.plantguard.incident.entity.AlertStatus;
import com.plantguard.incident.entity.ApprovalStatus;
import com.plantguard.incident.entity.Incident;
import com.plantguard.incident.entity.IncidentHistory;
import com.plantguard.incident.entity.IncidentStatus;
import com.plantguard.incident.entity.MitigationAction;
import com.plantguard.incident.entity.MitigationSource;
import com.plantguard.incident.entity.RiskAlert;
import com.plantguard.incident.repository.IncidentHistoryRepository;
import com.plantguard.incident.repository.IncidentRepository;
import com.plantguard.incident.repository.MitigationActionRepository;
import com.plantguard.incident.repository.RiskAlertRepository;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.realtime.PlantEventType;
import com.plantguard.realtime.PlantRealtimeEvent;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the incident lifecycle ({@code DETECTED -> TRIAGED -> APPROVED -> RESOLVED}),
 * mitigation approval gates, and audit history.
 */
@Service
@Transactional(readOnly = true)
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final MitigationActionRepository mitigationActionRepository;
    private final IncidentHistoryRepository incidentHistoryRepository;
    private final RiskAlertRepository riskAlertRepository;
    private final ProductionLineRepository productionLineRepository;
    private final MachineRepository machineRepository;
    private final PlantRepository plantRepository;
    private final ApplicationEventPublisher eventPublisher;

    public IncidentService(
        IncidentRepository incidentRepository,
        MitigationActionRepository mitigationActionRepository,
        IncidentHistoryRepository incidentHistoryRepository,
        RiskAlertRepository riskAlertRepository,
        ProductionLineRepository productionLineRepository,
        MachineRepository machineRepository,
        PlantRepository plantRepository,
        ApplicationEventPublisher eventPublisher
    ) {
        this.incidentRepository = incidentRepository;
        this.mitigationActionRepository = mitigationActionRepository;
        this.incidentHistoryRepository = incidentHistoryRepository;
        this.riskAlertRepository = riskAlertRepository;
        this.productionLineRepository = productionLineRepository;
        this.machineRepository = machineRepository;
        this.plantRepository = plantRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public IncidentResponse createIncident(CreateIncidentRequest request) {
        ProductionLine line = productionLineRepository.findById(request.productionLineId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Production line not found with id: " + request.productionLineId()
            ));

        Machine machine = null;
        if (request.machineId() != null) {
            machine = machineRepository.findById(request.machineId())
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));
            if (!machine.getProductionLine().getId().equals(line.getId())) {
                throw new InvalidRequestException("Machine does not belong to the specified production line");
            }
        }

        RiskAlert alert = null;
        if (request.riskAlertId() != null) {
            alert = riskAlertRepository.findById(request.riskAlertId())
                .orElseThrow(() -> new ResourceNotFoundException("Risk alert not found with id: " + request.riskAlertId()));
            if (!alert.getProductionLine().getId().equals(line.getId())) {
                throw new InvalidRequestException("Risk alert does not belong to the specified production line");
            }
            alert.setStatus(AlertStatus.ACKNOWLEDGED);
            riskAlertRepository.save(alert);
        }

        Incident incident = incidentRepository.save(new Incident(
            line.getPlant(),
            line,
            machine,
            alert,
            request.title().trim(),
            request.description().trim(),
            request.severity()
        ));

        String actor = (request.reportedBy() == null || request.reportedBy().isBlank())
            ? "SYSTEM"
            : request.reportedBy().trim();
        recordHistory(incident, null, IncidentStatus.DETECTED.name(), actor, "INCIDENT_DETECTED", incident.getTitle());
        eventPublisher.publishEvent(PlantRealtimeEvent.of(
            PlantEventType.INCIDENT_CREATED,
            incident.getPlant().getId(),
            incident.getId(),
            incident.getSeverity().name(),
            incident.getTitle(),
            Map.of("status", incident.getStatus().name())
        ));
        return IncidentResponse.from(incident);
    }

    @Transactional
    public IncidentResponse createFromAlert(UUID alertId, String reportedBy) {
        RiskAlert alert = riskAlertRepository.findById(alertId)
            .orElseThrow(() -> new ResourceNotFoundException("Risk alert not found with id: " + alertId));
        return createIncident(new CreateIncidentRequest(
            alert.getProductionLine().getId(),
            alert.getMachine() == null ? null : alert.getMachine().getId(),
            alert.getId(),
            alert.getHeadline(),
            alert.getRiskAssessment().getExplanation(),
            alert.getSeverity(),
            reportedBy
        ));
    }

    @Transactional
    public IncidentResponse triageIncident(UUID id, TriageIncidentRequest request) {
        Incident incident = findIncident(id);
        if (incident.getStatus() != IncidentStatus.DETECTED) {
            throw new InvalidRequestException(
                "Only DETECTED incidents can be triaged; current status is " + incident.getStatus()
            );
        }

        incident.setAssignedTo(request.assignedTo().trim());
        incident.setInvestigationNotes(request.investigationNotes().trim());
        if (request.severity() != null) {
            incident.setSeverity(request.severity());
        }
        incident.setStatus(IncidentStatus.TRIAGED);
        Incident saved = incidentRepository.save(incident);

        recordHistory(
            saved,
            IncidentStatus.DETECTED.name(),
            IncidentStatus.TRIAGED.name(),
            request.actor().trim(),
            "INCIDENT_TRIAGED",
            saved.getInvestigationNotes()
        );
        publishStatusChange(saved);
        return IncidentResponse.from(saved);
    }

    @Transactional
    public MitigationActionResponse addMitigation(UUID incidentId, CreateMitigationRequest request) {
        Incident incident = findIncident(incidentId);
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new InvalidRequestException("Cannot add mitigation actions to a RESOLVED incident");
        }

        MitigationAction action = mitigationActionRepository.save(new MitigationAction(
            incident,
            request.actionTitle().trim(),
            request.actionDescription().trim(),
            request.source() != null ? request.source() : MitigationSource.RULE
        ));

        String actor = (request.submittedBy() == null || request.submittedBy().isBlank())
            ? "SYSTEM"
            : request.submittedBy().trim();
        recordHistory(
            incident,
            incident.getStatus().name(),
            incident.getStatus().name(),
            actor,
            "MITIGATION_PROPOSED",
            action.getActionTitle() + " (" + action.getSource() + ")"
        );
        return MitigationActionResponse.from(action);
    }

    @Transactional
    public IncidentResponse decideApproval(UUID incidentId, IncidentApprovalRequest request) {
        Incident incident = findIncident(incidentId);
        if (incident.getStatus() != IncidentStatus.TRIAGED) {
            throw new InvalidRequestException(
                "Incident must be TRIAGED before manager approval; current status is " + incident.getStatus()
            );
        }

        if (request.mitigationActionId() != null) {
            MitigationAction action = mitigationActionRepository.findById(request.mitigationActionId())
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Mitigation action not found with id: " + request.mitigationActionId()
                ));
            if (!action.getIncident().getId().equals(incident.getId())) {
                throw new InvalidRequestException("Mitigation action does not belong to incident " + incident.getId());
            }
            action.setApprovalStatus(Boolean.TRUE.equals(request.approved())
                ? ApprovalStatus.APPROVED
                : ApprovalStatus.REJECTED);
            action.setDecidedBy(request.managerName().trim());
            action.setDecisionNotes(request.notes() == null ? null : request.notes().trim());
            action.setDecidedAt(Instant.now());
            mitigationActionRepository.save(action);
        }

        if (Boolean.TRUE.equals(request.approved())) {
            incident.setStatus(IncidentStatus.APPROVED);
            incident.setApprovedBy(request.managerName().trim());
            incident.setApprovedAt(Instant.now());
            Incident saved = incidentRepository.save(incident);
            recordHistory(
                saved,
                IncidentStatus.TRIAGED.name(),
                IncidentStatus.APPROVED.name(),
                request.managerName().trim(),
                "MITIGATION_APPROVED",
                request.notes()
            );
            publishStatusChange(saved);
            return IncidentResponse.from(saved);
        } else {
            recordHistory(
                incident,
                IncidentStatus.TRIAGED.name(),
                IncidentStatus.TRIAGED.name(),
                request.managerName().trim(),
                "MITIGATION_REJECTED",
                request.notes()
            );
            return IncidentResponse.from(incident);
        }
    }

    @Transactional
    public IncidentResponse resolveIncident(UUID id, ResolveIncidentRequest request) {
        Incident incident = findIncident(id);
        if (incident.getStatus() != IncidentStatus.APPROVED) {
            throw new InvalidRequestException(
                "Incident must be APPROVED before resolution; current status is " + incident.getStatus()
            );
        }

        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setResolvedBy(request.resolvedBy().trim());
        incident.setResolutionNotes(request.resolutionNotes().trim());
        incident.setResolvedAt(Instant.now());
        Incident saved = incidentRepository.save(incident);

        if (saved.getRiskAlert() != null) {
            RiskAlert alert = saved.getRiskAlert();
            alert.setStatus(AlertStatus.MITIGATED);
            riskAlertRepository.save(alert);
        }

        recordHistory(
            saved,
            IncidentStatus.APPROVED.name(),
            IncidentStatus.RESOLVED.name(),
            request.resolvedBy().trim(),
            "INCIDENT_RESOLVED",
            saved.getResolutionNotes()
        );
        publishStatusChange(saved);
        return IncidentResponse.from(saved);
    }

    public List<IncidentResponse> getIncidents(UUID plantId, IncidentStatus status) {
        List<Incident> incidents;
        if (plantId != null && status != null) {
            ensurePlantExists(plantId);
            incidents = incidentRepository.findByPlantIdAndStatusOrderByCreatedAtDesc(plantId, status);
        } else if (plantId != null) {
            ensurePlantExists(plantId);
            incidents = incidentRepository.findByPlantIdOrderByCreatedAtDesc(plantId);
        } else {
            incidents = incidentRepository.findAll();
        }
        return incidents.stream().map(IncidentResponse::from).toList();
    }

    public IncidentResponse getIncidentById(UUID id) {
        return IncidentResponse.from(findIncident(id));
    }

    public List<MitigationActionResponse> getMitigations(UUID incidentId) {
        findIncident(incidentId);
        return mitigationActionRepository.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
            .map(MitigationActionResponse::from)
            .toList();
    }

    public List<IncidentHistoryResponse> getHistory(UUID incidentId) {
        findIncident(incidentId);
        return incidentHistoryRepository.findByIncidentIdOrderByOccurredAtAsc(incidentId).stream()
            .map(IncidentHistoryResponse::from)
            .toList();
    }

    private Incident findIncident(UUID id) {
        return incidentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + id));
    }

    private void ensurePlantExists(UUID plantId) {
        if (!plantRepository.existsById(plantId)) {
            throw new ResourceNotFoundException("Plant not found with id: " + plantId);
        }
    }

    private void recordHistory(
        Incident incident,
        String fromStatus,
        String toStatus,
        String actor,
        String eventType,
        String notes
    ) {
        incidentHistoryRepository.save(new IncidentHistory(incident, fromStatus, toStatus, actor, eventType, notes));
    }

    private void publishStatusChange(Incident incident) {
        eventPublisher.publishEvent(PlantRealtimeEvent.of(
            PlantEventType.INCIDENT_STATUS_CHANGED,
            incident.getPlant().getId(),
            incident.getId(),
            incident.getSeverity().name(),
            "Incident " + incident.getTitle() + " transitioned to " + incident.getStatus(),
            Map.of("status", incident.getStatus().name())
        ));
    }
}
