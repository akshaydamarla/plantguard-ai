package com.plantguard.telemetry.dto;

import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Public API representation of a persisted {@link MachineTelemetry} record.
 */
public record TelemetryResponse(
    UUID id,
    UUID machineId,
    String machineCode,
    Instant recordedAt,
    Instant ingestedAt,
    BigDecimal temperatureC,
    BigDecimal vibrationMmS,
    BigDecimal pressureBar,
    BigDecimal motorCurrentA,
    Integer spindleSpeedRpm,
    BigDecimal powerKw,
    Integer outputUnitsPerHour,
    TelemetrySourceType sourceType,
    TelemetryQualityStatus qualityStatus,
    Map<String, Object> rawPayload
) {

    public static TelemetryResponse from(MachineTelemetry telemetry) {
        return new TelemetryResponse(
            telemetry.getId(),
            telemetry.getMachine().getId(),
            telemetry.getMachine().getCode(),
            telemetry.getRecordedAt(),
            telemetry.getIngestedAt(),
            telemetry.getTemperatureC(),
            telemetry.getVibrationMmS(),
            telemetry.getPressureBar(),
            telemetry.getMotorCurrentA(),
            telemetry.getSpindleSpeedRpm(),
            telemetry.getPowerKw(),
            telemetry.getOutputUnitsPerHour(),
            telemetry.getSourceType(),
            telemetry.getQualityStatus(),
            telemetry.getRawPayload()
        );
    }
}
