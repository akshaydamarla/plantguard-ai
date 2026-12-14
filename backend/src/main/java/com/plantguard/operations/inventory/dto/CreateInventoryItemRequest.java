package com.plantguard.operations.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Request payload for creating a raw-material inventory item for a plant.
 */
public record CreateInventoryItemRequest(
    @NotNull(message = "plantId is required")
    UUID plantId,

    @NotBlank(message = "materialCode is required")
    @Size(max = 80, message = "materialCode must not exceed 80 characters")
    String materialCode,

    @NotBlank(message = "materialName is required")
    @Size(max = 150, message = "materialName must not exceed 150 characters")
    String materialName,

    @NotBlank(message = "unitOfMeasure is required")
    @Size(max = 30, message = "unitOfMeasure must not exceed 30 characters")
    String unitOfMeasure,

    @DecimalMin(value = "0.000", message = "onHandQuantity must be 0 or greater")
    @Digits(integer = 11, fraction = 3, message = "onHandQuantity must match NUMERIC(14,3)")
    BigDecimal onHandQuantity,

    @DecimalMin(value = "0.000", message = "reservedQuantity must be 0 or greater")
    @Digits(integer = 11, fraction = 3, message = "reservedQuantity must match NUMERIC(14,3)")
    BigDecimal reservedQuantity,

    @DecimalMin(value = "0.000", message = "reorderLevel must be 0 or greater")
    @Digits(integer = 11, fraction = 3, message = "reorderLevel must match NUMERIC(14,3)")
    BigDecimal reorderLevel,

    @Size(max = 150, message = "supplierName must not exceed 150 characters")
    String supplierName,

    Instant expectedRestockAt
) {
}
