package com.plantguard.telemetry.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TelemetryNormalizationServiceTest {

    private final TelemetryNormalizationService service =
        new TelemetryNormalizationService(new TelemetryThresholdsProperties());

    @Test
    void marksExtremeSensorSpikeAsSuspect() {
        Plant plant = new Plant("PLT-1", "Plant", "Pune", "UTC");
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        Machine machine = new Machine(line, "M-1", "CNC 1", "CNC", MachineStatus.RUNNING, (short) 3);

        MachineTelemetry normalized = service.normalize(
            machine,
            new TelemetryIngestionRequest(
                null,
                Instant.now().minusSeconds(5),
                new BigDecimal("310.555"),
                new BigDecimal("2.1"),
                null, null, null, null, null, null, null
            )
        );

        assertThat(normalized.getTemperatureC()).isEqualByComparingTo("310.56");
        assertThat(normalized.getVibrationMmS()).isEqualByComparingTo("2.100");
        assertThat(normalized.getQualityStatus()).isEqualTo(TelemetryQualityStatus.SUSPECT);
    }
}
