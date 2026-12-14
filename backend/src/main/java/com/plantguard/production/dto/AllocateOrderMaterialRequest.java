package com.plantguard.production.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request payload for binding and allocating an inventory material to a production order.
 */
public record AllocateOrderMaterialRequest(
    @NotNull(message = "inventoryItemId is required")
    UUID inventoryItemId,

    @NotNull(message = "requiredQuantity is required")
    @DecimalMin(value = "0.001", message = "requiredQuantity must be greater than 0")
    @Digits(integer = 11, fraction = 3, message = "requiredQuantity must match NUMERIC(14,3)")
    BigDecimal requiredQuantity,

    @DecimalMin(value = "0.000", message = "allocatedQuantity must be 0 or greater")
    @Digits(integer = 11, fraction = 3, message = "allocatedQuantity must match NUMERIC(14,3)")
    BigDecimal allocatedQuantity
) {
}
