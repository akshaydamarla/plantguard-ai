package com.plantguard.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.incident.dto.CreateMitigationRequest;
import com.plantguard.incident.dto.IncidentApprovalRequest;
import com.plantguard.incident.dto.IncidentHistoryResponse;
import com.plantguard.incident.dto.IncidentResponse;
import com.plantguard.incident.dto.MitigationActionResponse;
import com.plantguard.incident.dto.ResolveIncidentRequest;
import com.plantguard.incident.dto.RiskAlertResponse;
import com.plantguard.incident.dto.TriageIncidentRequest;
import com.plantguard.incident.entity.AlertStatus;
import com.plantguard.incident.entity.ApprovalStatus;
import com.plantguard.incident.entity.IncidentStatus;
import com.plantguard.incident.entity.MitigationSource;
import com.plantguard.incident.service.IncidentService;
import com.plantguard.incident.service.RiskAlertService;
import com.plantguard.machine.dto.CreateMachineRequest;
import com.plantguard.machine.dto.MachineResponse;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.service.MachineService;
import com.plantguard.plant.dto.CreatePlantRequest;
import com.plantguard.plant.dto.PlantResponse;
import com.plantguard.plant.service.PlantService;
import com.plantguard.production.dto.CreateProductionLineRequest;
import com.plantguard.production.dto.ProductionLineResponse;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.service.ProductionLineService;
import com.plantguard.risk.dto.RiskAssessmentResponse;
import com.plantguard.risk.service.RiskAssessmentService;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import com.plantguard.telemetry.service.TelemetryService;
import com.plantguard.workorder.dto.CompleteWorkOrderRequest;
import com.plantguard.workorder.dto.CreateWorkOrderRequest;
import com.plantguard.workorder.dto.WorkOrderApprovalRequest;
import com.plantguard.workorder.dto.WorkOrderResponse;
import com.plantguard.workorder.entity.WorkOrderStatus;
import com.plantguard.workorder.service.WorkOrderService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class IncidentWorkflowIntegrationTest {

    @Autowired private PlantService plantService;
    @Autowired private ProductionLineService productionLineService;
    @Autowired private MachineService machineService;
    @Autowired private TelemetryService telemetryService;
    @Autowired private RiskAssessmentService riskAssessmentService;
    @Autowired private RiskAlertService riskAlertService;
    @Autowired private IncidentService incidentService;
    @Autowired private WorkOrderService workOrderService;

    @Test
    void executesFullRiskAlertIncidentApprovalWorkOrderAndResolutionLifecycle() {
        PlantResponse plant = plantService.createPlant(new CreatePlantRequest("PLT-INC-1", "Incident Plant", "Pune", "UTC"));
        ProductionLineResponse line = productionLineService.createProductionLine(
            new CreateProductionLineRequest(plant.id(), "LINE-INC-1", "CNC Line", ProductionLineStatus.RUNNING, 100)
        );
        MachineResponse machine = machineService.createMachine(
            new CreateMachineRequest(line.id(), "M-INC-1", "CNC 1", "CNC", MachineStatus.RUNNING, (short) 5)
        );

        telemetryService.ingestTelemetry(new TelemetryIngestionRequest(
            machine.id(), Instant.now().minusSeconds(30),
            new BigDecimal("95.00"), new BigDecimal("7.500"), new BigDecimal("6.20"),
            new BigDecimal("23.00"), 3100, new BigDecimal("14.50"), 55,
            TelemetrySourceType.SIMULATOR, Map.of()
        ));

        RiskAssessmentResponse assessment = riskAssessmentService.evaluateMachineRisk(machine.id());
        RiskAlertResponse alert = riskAlertService.createFromAssessment(assessment.id());
        assertThat(alert.status()).isEqualTo(AlertStatus.OPEN);

        IncidentResponse detected = incidentService.createFromAlert(alert.id(), "MONITOR");
        assertThat(detected.status()).isEqualTo(IncidentStatus.DETECTED);

        IncidentResponse triaged = incidentService.triageIncident(
            detected.id(),
            new TriageIncidentRequest("Maint-Lead", "Bearing temperature spiking", null, "Supervisor-1")
        );
        assertThat(triaged.status()).isEqualTo(IncidentStatus.TRIAGED);

        MitigationActionResponse mitigation = incidentService.addMitigation(
            triaged.id(),
            new CreateMitigationRequest("Reroute 30% batch", "Shift load to standby line", MitigationSource.AI_ADVISORY, "System")
        );

        IncidentResponse approved = incidentService.decideApproval(
            triaged.id(),
            new IncidentApprovalRequest(true, mitigation.id(), "Plant-Manager", "Approved for execution")
        );
        assertThat(approved.status()).isEqualTo(IncidentStatus.APPROVED);

        List<MitigationActionResponse> mitigations = incidentService.getMitigations(approved.id());
        assertThat(mitigations.get(0).approvalStatus()).isEqualTo(ApprovalStatus.APPROVED);

        WorkOrderResponse workOrder = workOrderService.createWorkOrder(new CreateWorkOrderRequest(
            approved.id(), "WO-INC-101", "Inspect spindle bearing", "Replace worn bearing", "Tech-7"
        ));
        assertThat(workOrder.status()).isEqualTo(WorkOrderStatus.PENDING_APPROVAL);

        assertThatThrownBy(() -> workOrderService.startWorkOrder(workOrder.id()))
            .isInstanceOf(InvalidRequestException.class);

        workOrderService.decideApproval(workOrder.id(), new WorkOrderApprovalRequest(true, "Plant-Manager"));
        workOrderService.startWorkOrder(workOrder.id());
        WorkOrderResponse completedWo = workOrderService.completeWorkOrder(
            workOrder.id(),
            new CompleteWorkOrderRequest("Bearing replaced and vibration normalized")
        );
        assertThat(completedWo.status()).isEqualTo(WorkOrderStatus.COMPLETED);

        IncidentResponse resolved = incidentService.resolveIncident(
            approved.id(),
            new ResolveIncidentRequest("Maint-Lead", "Work order WO-INC-101 completed")
        );
        assertThat(resolved.status()).isEqualTo(IncidentStatus.RESOLVED);
        assertThat(riskAlertService.getAlertById(alert.id()).status()).isEqualTo(AlertStatus.MITIGATED);

        List<IncidentHistoryResponse> history = incidentService.getHistory(resolved.id());
        assertThat(history).hasSize(5);
    }
}
