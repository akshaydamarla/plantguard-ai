package com.plantguard.telemetry.service;

import com.plantguard.machine.entity.Machine;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import org.springframework.stereotype.Service;

/**
 * Normalizes incoming telemetry measurements and classifies structural/plausibility quality status.
 */
@Service
public class TelemetryNormalizationService {

    private final TelemetryThresholdsProperties thresholds;

    public TelemetryNormalizationService(TelemetryThresholdsProperties thresholds) {
        this.thresholds = thresholds;
    }

    /**
     * Maps a validated request into a normalized {@link MachineTelemetry} entity.
     *
     * <p>{@link TelemetryQualityStatus#VALID} certifies ingestion and plausibility validation succeeded;
     * it does not imply the machine is operating within healthy target thresholds.</p>
     */
    public MachineTelemetry normalize(Machine machine, TelemetryIngestionRequest request) {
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
        telemetry.setQualityStatus(classifyQuality(telemetry));
        return telemetry;
    }

    private TelemetryQualityStatus classifyQuality(MachineTelemetry telemetry) {
        if (exceeds(telemetry.getTemperatureC(), thresholds.getMaxPlausibleTemperatureC())
            || exceeds(telemetry.getVibrationMmS(), thresholds.getMaxPlausibleVibrationMmS())
            || exceeds(telemetry.getPressureBar(), thresholds.getMaxPlausiblePressureBar())) {
            return TelemetryQualityStatus.SUSPECT;
        }
        if (telemetry.getSpindleSpeedRpm() != null
            && thresholds.getMaxPlausibleSpindleRpm() != null
            && telemetry.getSpindleSpeedRpm() > thresholds.getMaxPlausibleSpindleRpm()) {
            return TelemetryQualityStatus.SUSPECT;
        }
        return TelemetryQualityStatus.VALID;
    }

    private boolean exceeds(BigDecimal value, BigDecimal max) {
        return value != null && max != null && value.compareTo(max) > 0;
    }

    private BigDecimal normalizeScale(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }
}
