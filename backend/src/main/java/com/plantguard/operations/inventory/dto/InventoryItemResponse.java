package com.plantguard.operations.inventory.dto;

import com.plantguard.operations.inventory.entity.InventoryItem;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * API representation of an {@link InventoryItem}.
 */
public record InventoryItemResponse(
    UUID id,
    UUID plantId,
    String plantCode,
    String materialCode,
    String materialName,
    String unitOfMeasure,
    BigDecimal onHandQuantity,
    BigDecimal reservedQuantity,
    BigDecimal availableQuantity,
    BigDecimal reorderLevel,
    String supplierName,
    Instant expectedRestockAt,
    Instant updatedAt
) {

    public static InventoryItemResponse from(InventoryItem item) {
        return new InventoryItemResponse(
            item.getId(),
            item.getPlant().getId(),
            item.getPlant().getCode(),
            item.getMaterialCode(),
            item.getMaterialName(),
            item.getUnitOfMeasure(),
            item.getOnHandQuantity(),
            item.getReservedQuantity(),
            item.getAvailableQuantity(),
            item.getReorderLevel(),
            item.getSupplierName(),
            item.getExpectedRestockAt(),
            item.getUpdatedAt()
        );
    }
}
