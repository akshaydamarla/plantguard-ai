package com.plantguard.operations.quality.dto;

import com.plantguard.operations.quality.entity.InspectionResult;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Request payload for recording a quality inspection result.
 */
public record CreateQualityInspectionRequest(
    UUID productionOrderId,

    @NotNull(message = "productionLineId is required")
    UUID productionLineId,

    UUID machineId,

    @PastOrPresent(message = "inspectedAt cannot be in the future")
    Instant inspectedAt,

    @NotBlank(message = "characteristicName is required")
    @Size(max = 150, message = "characteristicName must not exceed 150 characters")
    String characteristicName,

    @NotNull(message = "measuredValue is required")
    @Digits(integer = 10, fraction = 4, message = "measuredValue must match NUMERIC(14,4)")
    BigDecimal measuredValue,

    @Size(max = 30, message = "unitOfMeasure must not exceed 30 characters")
    String unitOfMeasure,

    @Digits(integer = 10, fraction = 4, message = "lowerSpecLimit must match NUMERIC(14,4)")
    BigDecimal lowerSpecLimit,

    @Digits(integer = 10, fraction = 4, message = "upperSpecLimit must match NUMERIC(14,4)")
    BigDecimal upperSpecLimit,

    @NotNull(message = "sampleSize is required")
    @Min(value = 1, message = "sampleSize must be at least 1")
    Integer sampleSize,

    @Min(value = 0, message = "defectiveUnits must be 0 or greater")
    Integer defectiveUnits,

    @NotNull(message = "inspectionResult is required")
    InspectionResult inspectionResult,

    String notes
) {
}
