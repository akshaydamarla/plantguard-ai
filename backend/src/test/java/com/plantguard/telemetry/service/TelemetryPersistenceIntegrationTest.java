package com.plantguard.telemetry.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.dto.TelemetryResponse;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import com.plantguard.telemetry.repository.MachineTelemetryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class TelemetryPersistenceIntegrationTest {

    @Autowired
    private PlantRepository plantRepository;

    @Autowired
    private ProductionLineRepository productionLineRepository;

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private MachineTelemetryRepository machineTelemetryRepository;

    @Autowired
    private TelemetryService telemetryService;

    @Test
    void ingestsPersistsAndRejectsDuplicateTimestampInPostgres() {
        Plant plant = plantRepository.save(new Plant("PLT-INT-1", "Integration Plant", "Pune", "Asia/Kolkata"));
        ProductionLine line = productionLineRepository.save(
            new ProductionLine(plant, "LINE-INT-1", "Line 1", ProductionLineStatus.RUNNING, 100)
        );
        Machine machine = machineRepository.save(
            new Machine(line, "M-INT-1", "Spindle 1", "CNC", MachineStatus.RUNNING, (short) 4)
        );

        Instant recordedAt = Instant.parse("2026-12-14T11:30:00Z");
        TelemetryIngestionRequest request = new TelemetryIngestionRequest(
            machine.getId(),
            recordedAt,
            new BigDecimal("71.5"),
            new BigDecimal("2.8"),
            new BigDecimal("6.2"),
            new BigDecimal("14.1"),
            3400,
            new BigDecimal("10.5"),
            98,
            TelemetrySourceType.SIMULATOR,
            Map.of("batch", "B-01")
        );

        TelemetryResponse saved = telemetryService.ingestTelemetry(request);

        assertThat(saved.id()).isNotNull();
        assertThat(saved.qualityStatus()).isEqualTo(TelemetryQualityStatus.VALID);
        assertThat(machineTelemetryRepository.existsByMachineIdAndRecordedAt(machine.getId(), recordedAt)).isTrue();

        assertThatThrownBy(() -> telemetryService.ingestTelemetry(request))
            .isInstanceOf(DuplicateResourceException.class);
    }
}
