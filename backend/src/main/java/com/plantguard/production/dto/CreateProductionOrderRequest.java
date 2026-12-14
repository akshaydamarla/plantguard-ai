package com.plantguard.production.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Request payload for creating a production order on a production line.
 */
public record CreateProductionOrderRequest(
    @NotNull(message = "plantId is required")
    UUID plantId,

    @NotNull(message = "productionLineId is required")
    UUID productionLineId,

    @NotBlank(message = "orderNumber is required")
    @Size(max = 80, message = "orderNumber must not exceed 80 characters")
    String orderNumber,

    @NotBlank(message = "productCode is required")
    @Size(max = 80, message = "productCode must not exceed 80 characters")
    String productCode,

    @Size(max = 150, message = "productName must not exceed 150 characters")
    String productName,

    @NotNull(message = "plannedQuantity is required")
    @Min(value = 1, message = "plannedQuantity must be at least 1")
    Integer plannedQuantity,

    @Min(value = 1, message = "priority must be between 1 and 5")
    @Max(value = 5, message = "priority must be between 1 and 5")
    Short priority,

    @NotNull(message = "dueAt is required")
    Instant dueAt,

    @DecimalMin(value = "0.00", message = "orderValueAmount must be 0 or greater")
    @Digits(integer = 12, fraction = 2, message = "orderValueAmount must match NUMERIC(14,2)")
    BigDecimal orderValueAmount,

    @Pattern(regexp = "^[A-Za-z]{3}$", message = "currencyCode must be a 3-letter ISO code")
    String currencyCode
) {
}
