package com.plantguard.operations.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Request payload for updating stock quantities and restock metadata on an inventory item.
 */
public record UpdateInventoryItemRequest(
    @NotNull(message = "onHandQuantity is required")
    @DecimalMin(value = "0.000", message = "onHandQuantity must be 0 or greater")
    @Digits(integer = 11, fraction = 3, message = "onHandQuantity must match NUMERIC(14,3)")
    BigDecimal onHandQuantity,

    @NotNull(message = "reservedQuantity is required")
    @DecimalMin(value = "0.000", message = "reservedQuantity must be 0 or greater")
    @Digits(integer = 11, fraction = 3, message = "reservedQuantity must match NUMERIC(14,3)")
    BigDecimal reservedQuantity,

    @NotNull(message = "reorderLevel is required")
    @DecimalMin(value = "0.000", message = "reorderLevel must be 0 or greater")
    @Digits(integer = 11, fraction = 3, message = "reorderLevel must match NUMERIC(14,3)")
    BigDecimal reorderLevel,

    @Size(max = 150, message = "supplierName must not exceed 150 characters")
    String supplierName,

    Instant expectedRestockAt
) {
}
