package com.plantguard.telemetry.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.dto.TelemetryResponse;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import com.plantguard.telemetry.repository.MachineTelemetryRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TelemetryServiceTest {

    @Mock
    private MachineTelemetryRepository machineTelemetryRepository;

    @Mock
    private MachineRepository machineRepository;

    @Spy
    private TelemetryNormalizationService telemetryNormalizationService =
        new TelemetryNormalizationService(new TelemetryThresholdsProperties());

    @InjectMocks
    private TelemetryService telemetryService;

    @Test
    void ingestTelemetryNormalizesScalesAndAssignsBackendDefaults() {
        UUID machineId = UUID.randomUUID();
        UUID telemetryId = UUID.randomUUID();
        Machine machine = createMachine(machineId, "M-204");
        Instant recordedAt = Instant.parse("2026-12-14T10:00:00Z");

        when(machineRepository.findById(machineId)).thenReturn(Optional.of(machine));
        when(machineTelemetryRepository.existsByMachineIdAndRecordedAt(machineId, recordedAt)).thenReturn(false);
        when(machineTelemetryRepository.saveAndFlush(any(MachineTelemetry.class))).thenAnswer(inv -> {
            MachineTelemetry saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", telemetryId);
            ReflectionTestUtils.setField(saved, "ingestedAt", Instant.parse("2026-12-14T10:00:01Z"));
            return saved;
        });

        TelemetryIngestionRequest request = new TelemetryIngestionRequest(
            machineId,
            recordedAt,
            new BigDecimal("72.5"),
            new BigDecimal("3.1"),
            new BigDecimal("6.4"),
            new BigDecimal("14"),
            3600,
            new BigDecimal("9.8"),
            105,
            null,
            null
        );

        TelemetryResponse response = telemetryService.ingestTelemetry(request);

        assertThat(response.id()).isEqualTo(telemetryId);
        assertThat(response.machineId()).isEqualTo(machineId);
        assertThat(response.machineCode()).isEqualTo("M-204");
        assertThat(response.temperatureC()).isEqualByComparingTo("72.50");
        assertThat(response.temperatureC().scale()).isEqualTo(2);
        assertThat(response.vibrationMmS()).isEqualByComparingTo("3.100");
        assertThat(response.vibrationMmS().scale()).isEqualTo(3);
        assertThat(response.sourceType()).isEqualTo(TelemetrySourceType.SIMULATOR);
        assertThat(response.qualityStatus()).isEqualTo(TelemetryQualityStatus.VALID);
        assertThat(response.rawPayload()).isEmpty();
    }

    @Test
    void ingestTelemetryRejectsEmptyMeasurements() {
        TelemetryIngestionRequest empty = new TelemetryIngestionRequest(
            UUID.randomUUID(),
            Instant.now().minusSeconds(10),
            null, null, null, null, null, null, null,
            TelemetrySourceType.SENSOR,
            null
        );

        assertThatThrownBy(() -> telemetryService.ingestTelemetry(empty))
            .isInstanceOf(InvalidRequestException.class);

        verify(machineRepository, never()).findById(any());
    }

    @Test
    void ingestTelemetryThrowsNotFoundWhenMachineMissing() {
        UUID missingMachineId = UUID.randomUUID();
        when(machineRepository.findById(missingMachineId)).thenReturn(Optional.empty());

        TelemetryIngestionRequest request = new TelemetryIngestionRequest(
            missingMachineId,
            Instant.now().minusSeconds(10),
            new BigDecimal("65.00"),
            null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> telemetryService.ingestTelemetry(request))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void ingestTelemetryThrowsDuplicateOnPreCheck() {
        UUID machineId = UUID.randomUUID();
        Machine machine = createMachine(machineId, "M-204");
        Instant recordedAt = Instant.parse("2026-12-14T10:00:00Z");

        when(machineRepository.findById(machineId)).thenReturn(Optional.of(machine));
        when(machineTelemetryRepository.existsByMachineIdAndRecordedAt(machineId, recordedAt)).thenReturn(true);

        TelemetryIngestionRequest request = new TelemetryIngestionRequest(
            machineId,
            recordedAt,
            new BigDecimal("65.00"),
            null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> telemetryService.ingestTelemetry(request))
            .isInstanceOf(DuplicateResourceException.class);
        verify(machineTelemetryRepository, never()).saveAndFlush(any());
    }

    @Test
    void ingestTelemetryTranslatesUniqueConstraintViolationToDuplicateResource() {
        UUID machineId = UUID.randomUUID();
        Machine machine = createMachine(machineId, "M-204");
        Instant recordedAt = Instant.parse("2026-12-14T10:00:00Z");

        when(machineRepository.findById(machineId)).thenReturn(Optional.of(machine));
        when(machineTelemetryRepository.existsByMachineIdAndRecordedAt(machineId, recordedAt)).thenReturn(false);

        ConstraintViolationException cve = new ConstraintViolationException(
            "duplicate key value violates unique constraint",
            new SQLException("duplicate"),
            TelemetryService.UNIQUE_TELEMETRY_CONSTRAINT
        );
        when(machineTelemetryRepository.saveAndFlush(any(MachineTelemetry.class)))
            .thenThrow(new DataIntegrityViolationException("constraint", cve));

        TelemetryIngestionRequest request = new TelemetryIngestionRequest(
            machineId,
            recordedAt,
            new BigDecimal("65.00"),
            null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> telemetryService.ingestTelemetry(request))
            .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void ingestTelemetryDoesNotTranslateUnrelatedDataIntegrityViolation() {
        UUID machineId = UUID.randomUUID();
        Machine machine = createMachine(machineId, "M-204");
        Instant recordedAt = Instant.parse("2026-12-14T10:00:00Z");

        when(machineRepository.findById(machineId)).thenReturn(Optional.of(machine));
        when(machineTelemetryRepository.existsByMachineIdAndRecordedAt(machineId, recordedAt)).thenReturn(false);

        ConstraintViolationException unrelated = new ConstraintViolationException(
            "check constraint violated",
            new SQLException("check"),
            "chk_other_constraint"
        );
        when(machineTelemetryRepository.saveAndFlush(any(MachineTelemetry.class)))
            .thenThrow(new DataIntegrityViolationException("unrelated", unrelated));

        TelemetryIngestionRequest request = new TelemetryIngestionRequest(
            machineId,
            recordedAt,
            new BigDecimal("65.00"),
            null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> telemetryService.ingestTelemetry(request))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Machine createMachine(UUID machineId, String code) {
        Plant plant = new Plant("PLT-01", "Plant", "Pune", "UTC");
        ReflectionTestUtils.setField(plant, "id", UUID.randomUUID());
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        ReflectionTestUtils.setField(line, "id", UUID.randomUUID());
        Machine machine = new Machine(line, code, "CNC Machine", "CNC", MachineStatus.RUNNING, (short) 4);
        ReflectionTestUtils.setField(machine, "id", machineId);
        return machine;
    }
}
