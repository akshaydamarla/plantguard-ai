package com.plantguard.simulator.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.inventory.repository.InventoryItemRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.simulator.SimulationScenario;
import com.plantguard.simulator.dto.SimulationResultResponse;
import com.plantguard.simulator.dto.SimulationRunRequest;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.repository.MachineTelemetryRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "plantguard.simulator.enabled=true")
@Transactional
class PlantSimulatorIntegrationTest {

    @Autowired
    private PlantSimulatorService simulatorService;
    @Autowired
    private PlantRepository plantRepository;
    @Autowired
    private ProductionLineRepository productionLineRepository;
    @Autowired
    private MachineRepository machineRepository;
    @Autowired
    private MachineTelemetryRepository telemetryRepository;
    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @Test
    void executesDeterministicScenariosAcrossMultiPlantTopology() {
        SimulationResultResponse bootstrap = simulatorService.bootstrapDemoTopology();
        assertThat(bootstrap.plantsAffected()).isEqualTo(2);

        Plant pune = plantRepository.findByCode("SIM-PLT-1").orElseThrow();
        ProductionLine cncLine = productionLineRepository.findByPlantIdAndCode(pune.getId(), "SIM-L2").orElseThrow();
        Machine cnc = machineRepository.findByProductionLineIdAndCode(cncLine.getId(), "SIM-M204").orElseThrow();

        Instant t1 = Instant.now().minusSeconds(30);
        SimulationResultResponse abnormal = simulatorService.runSimulationStep(
            new SimulationRunRequest(null, cnc.getId(), SimulationScenario.ABNORMAL_TELEMETRY, t1, 99L)
        );
        assertThat(abnormal.telemetryRecordsCreated()).isEqualTo(1);
        MachineTelemetry abnormalReading = telemetryRepository.findById(abnormal.telemetryIds().get(0)).orElseThrow();
        assertThat(abnormalReading.getTemperatureC()).isGreaterThanOrEqualTo(new java.math.BigDecimal("88.00"));
        assertThat(abnormalReading.getVibrationMmS()).isGreaterThanOrEqualTo(new java.math.BigDecimal("6.200"));

        SimulationResultResponse quality = simulatorService.runSimulationStep(
            new SimulationRunRequest(null, cnc.getId(), SimulationScenario.QUALITY_DEVIATION, t1.minusSeconds(10), 99L)
        );
        assertThat(quality.qualityInspectionsCreated()).isEqualTo(1);

        simulatorService.runSimulationStep(
            new SimulationRunRequest(null, cnc.getId(), SimulationScenario.MACHINE_DOWNTIME, t1.minusSeconds(20), 99L)
        );
        assertThat(machineRepository.findById(cnc.getId()).orElseThrow().getStatus()).isEqualTo(MachineStatus.DOWN);

        simulatorService.runSimulationStep(
            new SimulationRunRequest(null, cnc.getId(), SimulationScenario.PRODUCTION_SLOWDOWN, t1.minusSeconds(30), 99L)
        );
        assertThat(productionLineRepository.findById(cncLine.getId()).orElseThrow().getStatus())
            .isEqualTo(ProductionLineStatus.AT_RISK);

        SimulationResultResponse shortage = simulatorService.runSimulationStep(
            new SimulationRunRequest(pune.getId(), null, SimulationScenario.MATERIAL_SHORTAGE, t1.minusSeconds(40), 99L)
        );
        assertThat(shortage.inventoryItemsAffected()).isEqualTo(1);
        InventoryItem steel = inventoryItemRepository.findByPlantIdAndMaterialCode(pune.getId(), "SIM-STL-01").orElseThrow();
        assertThat(steel.getOnHandQuantity()).isLessThan(steel.getReorderLevel());
    }
}
