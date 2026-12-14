package com.plantguard.telemetry.dto;

import com.plantguard.telemetry.entity.TelemetrySourceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Request payload for ingesting a single machine telemetry reading.
 * Telemetry quality status is owned and assigned by the backend, not accepted from clients.
 */
public record TelemetryIngestionRequest(
    @NotNull(message = "machineId is required")
    UUID machineId,

    @NotNull(message = "recordedAt is required")
    @PastOrPresent(message = "recordedAt cannot be in the future")
    Instant recordedAt,

    @DecimalMin(value = "0.00", message = "temperatureC must be 0 or greater")
    @Digits(integer = 6, fraction = 2, message = "temperatureC must match NUMERIC(8,2) precision")
    BigDecimal temperatureC,

    @DecimalMin(value = "0.000", message = "vibrationMmS must be 0 or greater")
    @Digits(integer = 5, fraction = 3, message = "vibrationMmS must match NUMERIC(8,3) precision")
    BigDecimal vibrationMmS,

    @DecimalMin(value = "0.00", message = "pressureBar must be 0 or greater")
    @Digits(integer = 6, fraction = 2, message = "pressureBar must match NUMERIC(8,2) precision")
    BigDecimal pressureBar,

    @DecimalMin(value = "0.00", message = "motorCurrentA must be 0 or greater")
    @Digits(integer = 6, fraction = 2, message = "motorCurrentA must match NUMERIC(8,2) precision")
    BigDecimal motorCurrentA,

    @Min(value = 0, message = "spindleSpeedRpm must be 0 or greater")
    Integer spindleSpeedRpm,

    @DecimalMin(value = "0.00", message = "powerKw must be 0 or greater")
    @Digits(integer = 6, fraction = 2, message = "powerKw must match NUMERIC(8,2) precision")
    BigDecimal powerKw,

    @Min(value = 0, message = "outputUnitsPerHour must be 0 or greater")
    Integer outputUnitsPerHour,

    TelemetrySourceType sourceType,

    Map<String, Object> rawPayload
) {

    public boolean hasAnyMeasurement() {
        return temperatureC != null
            || vibrationMmS != null
            || pressureBar != null
            || motorCurrentA != null
            || spindleSpeedRpm != null
            || powerKw != null
            || outputUnitsPerHour != null;
    }
}
