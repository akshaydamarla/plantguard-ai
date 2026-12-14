package com.plantguard.production.dto;

import com.plantguard.production.entity.ProductionOrderStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Request payload for updating production order progress and status.
 */
public record UpdateProductionOrderRequest(
    @NotNull(message = "completedQuantity is required")
    @Min(value = 0, message = "completedQuantity must be 0 or greater")
    Integer completedQuantity,

    @NotNull(message = "status is required")
    ProductionOrderStatus status,

    Instant dueAt
) {
}
