package com.plantguard.risk.service;

import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.inventory.repository.InventoryItemRepository;
import com.plantguard.operations.quality.entity.QualityInspection;
import com.plantguard.operations.quality.repository.QualityInspectionRepository;
import com.plantguard.operations.shift.entity.AttendanceStatus;
import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.operations.shift.repository.ShiftAssignmentRepository;
import com.plantguard.operations.shift.repository.ShiftRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.production.repository.ProductionOrderRepository;
import com.plantguard.realtime.PlantEventType;
import com.plantguard.realtime.PlantRealtimeEvent;
import com.plantguard.risk.dto.PlantRiskSummaryResponse;
import com.plantguard.risk.dto.RiskAssessmentResponse;
import com.plantguard.risk.entity.RiskAssessment;
import com.plantguard.risk.entity.RiskFactor;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.repository.RiskAssessmentRepository;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.repository.MachineTelemetryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrates loading operational state, executing the deterministic {@link RiskScoringEngine},
 * and persisting explainable {@link RiskAssessment} snapshots.
 */
@Service
@Transactional(readOnly = true)
public class RiskAssessmentService {

    private static final List<ProductionOrderStatus> ACTIVE_ORDER_STATUSES = List.of(
        ProductionOrderStatus.RELEASED,
        ProductionOrderStatus.IN_PROGRESS,
        ProductionOrderStatus.ON_HOLD
    );

    private final RiskScoringEngine scoringEngine;
    private final RiskAssessmentRepository riskAssessmentRepository;
    private final PlantRepository plantRepository;
    private final ProductionLineRepository productionLineRepository;
    private final MachineRepository machineRepository;
    private final MachineTelemetryRepository machineTelemetryRepository;
    private final ProductionOrderRepository productionOrderRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final QualityInspectionRepository qualityInspectionRepository;
    private final ShiftRepository shiftRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ApplicationEventPublisher eventPublisher;

    public RiskAssessmentService(
        RiskScoringEngine scoringEngine,
        RiskAssessmentRepository riskAssessmentRepository,
        PlantRepository plantRepository,
        ProductionLineRepository productionLineRepository,
        MachineRepository machineRepository,
        MachineTelemetryRepository machineTelemetryRepository,
        ProductionOrderRepository productionOrderRepository,
        InventoryItemRepository inventoryItemRepository,
        QualityInspectionRepository qualityInspectionRepository,
        ShiftRepository shiftRepository,
        ShiftAssignmentRepository shiftAssignmentRepository,
        ApplicationEventPublisher eventPublisher
    ) {
        this.scoringEngine = scoringEngine;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.plantRepository = plantRepository;
        this.productionLineRepository = productionLineRepository;
        this.machineRepository = machineRepository;
        this.machineTelemetryRepository = machineTelemetryRepository;
        this.productionOrderRepository = productionOrderRepository;
        this.inventoryItemRepository = inventoryItemRepository;
        this.qualityInspectionRepository = qualityInspectionRepository;
        this.shiftRepository = shiftRepository;
        this.shiftAssignmentRepository = shiftAssignmentRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public RiskAssessmentResponse evaluateMachineRisk(UUID machineId) {
        Machine machine = machineRepository.findById(machineId)
            .orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + machineId));
        ProductionLine line = machine.getProductionLine();
        Plant plant = line.getPlant();

        MachineTelemetry latestTelemetry = machineTelemetryRepository
            .findFirstByMachineIdOrderByRecordedAtDesc(machine.getId())
            .orElse(null);

        List<QualityInspection> machineInspections = qualityInspectionRepository
            .findByMachineIdOrderByInspectedAtDesc(machine.getId());
        QualityInspection latestInspection = machineInspections.isEmpty()
            ? qualityInspectionRepository.findByProductionLineIdOrderByInspectedAtDesc(line.getId())
                .stream().findFirst().orElse(null)
            : machineInspections.get(0);

        return persistAssessment(plant, line, machine, machine.getStatus(), latestTelemetry, latestInspection);
    }

    @Transactional
    public RiskAssessmentResponse evaluateLineRisk(UUID lineId) {
        ProductionLine line = productionLineRepository.findById(lineId)
            .orElseThrow(() -> new ResourceNotFoundException("Production line not found with id: " + lineId));
        Plant plant = line.getPlant();

        List<Machine> machines = machineRepository.findByProductionLineId(line.getId());
        MachineTelemetry latestTelemetry = null;
        MachineStatus worstMachineStatus = MachineStatus.RUNNING;
        for (Machine m : machines) {
            if (m.getStatus() == MachineStatus.DOWN) {
                worstMachineStatus = MachineStatus.DOWN;
            } else if (m.getStatus() == MachineStatus.MAINTENANCE && worstMachineStatus != MachineStatus.DOWN) {
                worstMachineStatus = MachineStatus.MAINTENANCE;
            }
            MachineTelemetry candidate = machineTelemetryRepository
                .findFirstByMachineIdOrderByRecordedAtDesc(m.getId())
                .orElse(null);
            if (candidate != null && (latestTelemetry == null
                || candidate.getRecordedAt().isAfter(latestTelemetry.getRecordedAt()))) {
                latestTelemetry = candidate;
            }
        }

        QualityInspection latestInspection = qualityInspectionRepository
            .findByProductionLineIdOrderByInspectedAtDesc(line.getId())
            .stream().findFirst().orElse(null);

        return persistAssessment(plant, line, null, worstMachineStatus, latestTelemetry, latestInspection);
    }

    public List<RiskAssessmentResponse> getAssessments(UUID plantId, UUID productionLineId) {
        List<RiskAssessment> assessments;
        if (productionLineId != null) {
            if (!productionLineRepository.existsById(productionLineId)) {
                throw new ResourceNotFoundException("Production line not found with id: " + productionLineId);
            }
            assessments = riskAssessmentRepository.findByProductionLineIdOrderByAssessedAtDesc(productionLineId);
        } else if (plantId != null) {
            if (!plantRepository.existsById(plantId)) {
                throw new ResourceNotFoundException("Plant not found with id: " + plantId);
            }
            assessments = riskAssessmentRepository.findByPlantIdOrderByAssessedAtDesc(plantId);
        } else {
            assessments = riskAssessmentRepository.findAll();
        }
        return assessments.stream().map(RiskAssessmentResponse::from).toList();
    }

    public RiskAssessmentResponse getAssessmentById(UUID id) {
        RiskAssessment assessment = riskAssessmentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Risk assessment not found with id: " + id));
        return RiskAssessmentResponse.from(assessment);
    }

    public PlantRiskSummaryResponse getPlantRiskSummary(UUID plantId) {
        Plant plant = plantRepository.findById(plantId)
            .orElseThrow(() -> new ResourceNotFoundException("Plant not found with id: " + plantId));
        List<ProductionLine> lines = productionLineRepository.findByPlantId(plantId);

        List<RiskAssessmentResponse> latestPerLine = new ArrayList<>();
        int totalRisk = 0;
        int highOrCritical = 0;
        BigDecimal totalRevenueAtRisk = BigDecimal.ZERO;

        for (ProductionLine line : lines) {
            RiskAssessment latest = riskAssessmentRepository
                .findFirstByProductionLineIdOrderByAssessedAtDesc(line.getId())
                .orElse(null);
            if (latest != null) {
                latestPerLine.add(RiskAssessmentResponse.from(latest));
                totalRisk += latest.getRiskScore();
                totalRevenueAtRisk = totalRevenueAtRisk.add(latest.getRevenueAtRisk());
                if (latest.getSeverity() == RiskSeverity.HIGH || latest.getSeverity() == RiskSeverity.CRITICAL) {
                    highOrCritical++;
                }
            }
        }

        int avgRisk = latestPerLine.isEmpty() ? 0 : totalRisk / latestPerLine.size();
        int healthScore = Math.max(0, 100 - avgRisk);

        return new PlantRiskSummaryResponse(
            plant.getId(),
            plant.getCode(),
            healthScore,
            totalRevenueAtRisk,
            highOrCritical,
            latestPerLine
        );
    }

    private RiskAssessmentResponse persistAssessment(
        Plant plant,
        ProductionLine line,
        Machine machine,
        MachineStatus machineStatus,
        MachineTelemetry latestTelemetry,
        QualityInspection latestInspection
    ) {
        Instant now = Instant.now();
        List<ProductionOrder> activeOrders = productionOrderRepository
            .findByProductionLineIdAndStatusInOrderByDueAtAsc(line.getId(), ACTIVE_ORDER_STATUSES);
        List<InventoryItem> inventory = inventoryItemRepository.findByPlantIdOrderByMaterialCodeAsc(plant.getId());
        Shift activeShift = shiftRepository
            .findByPlantIdAndStatusOrderByStartsAtDesc(plant.getId(), ShiftStatus.ACTIVE)
            .stream().findFirst().orElse(null);

        int absentCount = 0;
        if (activeShift != null) {
            absentCount = (int) shiftAssignmentRepository.findByShiftId(activeShift.getId()).stream()
                .filter(a -> a.getProductionLine().getId().equals(line.getId())
                    && a.getAttendanceStatus() == AttendanceStatus.ABSENT)
                .count();
        }

        RiskScoringEngine.RiskCalculationResult calculated = scoringEngine.calculate(
            new RiskScoringEngine.RiskEvaluationInput(
                now,
                machineStatus,
                line.getStatus(),
                line.getTargetOutputPerHour(),
                latestTelemetry,
                activeOrders,
                inventory,
                latestInspection,
                activeShift,
                absentCount
            )
        );

        RiskAssessment assessment = new RiskAssessment(
            plant,
            line,
            machine,
            calculated.riskScore(),
            calculated.severity(),
            calculated.primaryRiskType(),
            calculated.revenueAtRisk(),
            calculated.explanation(),
            now
        );
        for (RiskScoringEngine.FactorScore f : calculated.factors()) {
            assessment.addFactor(new RiskFactor(f.category(), f.points(), f.description(), f.metricValue()));
        }

        RiskAssessment saved = riskAssessmentRepository.save(assessment);
        if (saved.getSeverity() == RiskSeverity.HIGH || saved.getSeverity() == RiskSeverity.CRITICAL) {
            eventPublisher.publishEvent(PlantRealtimeEvent.of(
                PlantEventType.HIGH_RISK_DETECTED,
                plant.getId(),
                saved.getId(),
                saved.getSeverity().name(),
                "High risk detected on line " + line.getCode() + " (score " + saved.getRiskScore() + ")",
                Map.of("riskScore", saved.getRiskScore(), "primaryRiskType", saved.getPrimaryRiskType().name())
            ));
        }
        return RiskAssessmentResponse.from(saved);
    }
}
