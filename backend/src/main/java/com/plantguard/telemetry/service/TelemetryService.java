package com.plantguard.telemetry.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.dto.TelemetryResponse;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import com.plantguard.telemetry.repository.MachineTelemetryRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Validates, normalizes, and persists incoming machine telemetry readings.
 */
@Service
@Transactional(readOnly = true)
public class TelemetryService {

    static final String UNIQUE_TELEMETRY_CONSTRAINT = "uq_machine_telemetry_machine_recorded";
    private static final int DEFAULT_PAGE_LIMIT = 50;
    private static final int MAX_PAGE_LIMIT = 500;

    private final MachineTelemetryRepository machineTelemetryRepository;
    private final MachineRepository machineRepository;

    public TelemetryService(
        MachineTelemetryRepository machineTelemetryRepository,
        MachineRepository machineRepository
    ) {
        this.machineTelemetryRepository = machineTelemetryRepository;
        this.machineRepository = machineRepository;
    }

    /**
     * Ingests a machine telemetry reading after structural validation and scale normalization.
     *
     * <p>Assigning {@link TelemetryQualityStatus#VALID} indicates that ingestion validation succeeded,
     * not that the machine is operating within normal physical bounds.</p>
     */
    @Transactional
    public TelemetryResponse ingestTelemetry(TelemetryIngestionRequest request) {
        if (!request.hasAnyMeasurement()) {
            throw new InvalidRequestException("Telemetry payload must include at least one measurement");
        }

        Machine machine = machineRepository.findById(request.machineId())
            .orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));

        if (machineTelemetryRepository.existsByMachineIdAndRecordedAt(machine.getId(), request.recordedAt())) {
            throw new DuplicateResourceException(
                "Telemetry reading already exists for machine " + machine.getId()
                    + " at " + request.recordedAt()
            );
        }

        MachineTelemetry telemetry = new MachineTelemetry(machine, request.recordedAt());
        telemetry.setTemperatureC(normalizeScale(request.temperatureC(), 2));
        telemetry.setVibrationMmS(normalizeScale(request.vibrationMmS(), 3));
        telemetry.setPressureBar(normalizeScale(request.pressureBar(), 2));
        telemetry.setMotorCurrentA(normalizeScale(request.motorCurrentA(), 2));
        telemetry.setSpindleSpeedRpm(request.spindleSpeedRpm());
        telemetry.setPowerKw(normalizeScale(request.powerKw(), 2));
        telemetry.setOutputUnitsPerHour(request.outputUnitsPerHour());
        telemetry.setSourceType(request.sourceType() != null ? request.sourceType() : TelemetrySourceType.SIMULATOR);
        telemetry.setRawPayload(request.rawPayload() != null ? new HashMap<>(request.rawPayload()) : new HashMap<>());

        // Structural validation succeeded; VALID certifies ingestion integrity, not healthy machine operation.
        telemetry.setQualityStatus(TelemetryQualityStatus.VALID);

        try {
            MachineTelemetry saved = machineTelemetryRepository.saveAndFlush(telemetry);
            return TelemetryResponse.from(saved);
        } catch (DataIntegrityViolationException ex) {
            if (isUniqueTelemetryViolation(ex)) {
                throw new DuplicateResourceException(
                    "Telemetry reading already exists for machine " + machine.getId()
                        + " at " + request.recordedAt()
                );
            }
            throw ex;
        }
    }

    public List<TelemetryResponse> getRecentTelemetry(UUID machineId, Integer limit) {
        if (!machineRepository.existsById(machineId)) {
            throw new ResourceNotFoundException("Machine not found with id: " + machineId);
        }
        int effectiveLimit = limit == null ? DEFAULT_PAGE_LIMIT : Math.max(1, Math.min(limit, MAX_PAGE_LIMIT));
        return machineTelemetryRepository.findByMachineIdOrderByRecordedAtDesc(
                machineId,
                PageRequest.of(0, effectiveLimit)
            )
            .stream()
            .map(TelemetryResponse::from)
            .toList();
    }

    private BigDecimal normalizeScale(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }

    private boolean isUniqueTelemetryViolation(DataIntegrityViolationException ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof ConstraintViolationException cve
                && cve.getConstraintName() != null
                && cve.getConstraintName().toLowerCase(Locale.ROOT).contains(UNIQUE_TELEMETRY_CONSTRAINT)) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains(UNIQUE_TELEMETRY_CONSTRAINT)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
