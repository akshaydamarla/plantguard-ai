package com.plantguard.production.dto;

import com.plantguard.production.entity.ProductionOrderMaterial;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * API representation of a {@link ProductionOrderMaterial}.
 */
public record ProductionOrderMaterialResponse(
    UUID id,
    UUID productionOrderId,
    UUID inventoryItemId,
    String materialCode,
    String materialName,
    BigDecimal requiredQuantity,
    BigDecimal allocatedQuantity
) {

    public static ProductionOrderMaterialResponse from(ProductionOrderMaterial material) {
        return new ProductionOrderMaterialResponse(
            material.getId(),
            material.getProductionOrder().getId(),
            material.getInventoryItem().getId(),
            material.getInventoryItem().getMaterialCode(),
            material.getInventoryItem().getMaterialName(),
            material.getRequiredQuantity(),
            material.getAllocatedQuantity()
        );
    }
}
