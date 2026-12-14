package com.plantguard.production.dto;

import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * API representation of a {@link ProductionOrder}.
 */
public record ProductionOrderResponse(
    UUID id,
    UUID plantId,
    UUID productionLineId,
    String productionLineCode,
    String orderNumber,
    String productCode,
    String productName,
    Integer plannedQuantity,
    Integer completedQuantity,
    Short priority,
    ProductionOrderStatus status,
    Instant dueAt,
    Instant startedAt,
    Instant completedAt,
    BigDecimal orderValueAmount,
    String currencyCode,
    Instant createdAt,
    Instant updatedAt
) {

    public static ProductionOrderResponse from(ProductionOrder order) {
        return new ProductionOrderResponse(
            order.getId(),
            order.getPlant().getId(),
            order.getProductionLine().getId(),
            order.getProductionLine().getCode(),
            order.getOrderNumber(),
            order.getProductCode(),
            order.getProductName(),
            order.getPlannedQuantity(),
            order.getCompletedQuantity(),
            order.getPriority(),
            order.getStatus(),
            order.getDueAt(),
            order.getStartedAt(),
            order.getCompletedAt(),
            order.getOrderValueAmount(),
            order.getCurrencyCode(),
            order.getCreatedAt(),
            order.getUpdatedAt()
        );
    }
}
