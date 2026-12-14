package com.plantguard.risk.service;

import static org.assertj.core.api.Assertions.assertThat;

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
import com.plantguard.risk.dto.PlantRiskSummaryResponse;
import com.plantguard.risk.dto.RiskAssessmentResponse;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import com.plantguard.telemetry.service.TelemetryService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class RiskAssessmentIntegrationTest {

    @Autowired
    private PlantService plantService;
    @Autowired
    private ProductionLineService productionLineService;
    @Autowired
    private MachineService machineService;
    @Autowired
    private TelemetryService telemetryService;
    @Autowired
    private RiskAssessmentService riskAssessmentService;

    @Test
    void ingestsTelemetryAndRecalculatesPersistedExplainableRisk() {
        PlantResponse plant = plantService.createPlant(new CreatePlantRequest("PLT-RSK-1", "Risk Plant", "Pune", "UTC"));
        ProductionLineResponse line = productionLineService.createProductionLine(
            new CreateProductionLineRequest(plant.id(), "LINE-RSK-1", "CNC Line", ProductionLineStatus.RUNNING, 100)
        );
        MachineResponse machine = machineService.createMachine(
            new CreateMachineRequest(line.id(), "M-RSK-1", "CNC Spindle", "CNC", MachineStatus.RUNNING, (short) 5)
        );

        telemetryService.ingestTelemetry(new TelemetryIngestionRequest(
            machine.id(), Instant.now().minusSeconds(60),
            new BigDecimal("94.00"), new BigDecimal("7.100"), new BigDecimal("6.20"),
            new BigDecimal("22.00"), 3100, new BigDecimal("14.00"), 60,
            TelemetrySourceType.SIMULATOR, Map.of()
        ));

        RiskAssessmentResponse machineRisk = riskAssessmentService.evaluateMachineRisk(machine.id());
        assertThat(machineRisk.riskScore()).isGreaterThanOrEqualTo((short) 50);
        assertThat(machineRisk.severity()).isIn(RiskSeverity.HIGH, RiskSeverity.CRITICAL);
        assertThat(machineRisk.factors()).isNotEmpty();

        RiskAssessmentResponse lineRisk = riskAssessmentService.evaluateLineRisk(line.id());
        assertThat(lineRisk.id()).isNotNull();

        PlantRiskSummaryResponse summary = riskAssessmentService.getPlantRiskSummary(plant.id());
        assertThat(summary.highOrCriticalLinesCount()).isEqualTo(1);
    }
}
