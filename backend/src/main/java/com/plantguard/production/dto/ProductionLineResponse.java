package com.plantguard.production.dto;

import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Public API representation of a {@link ProductionLine}.
 */
public record ProductionLineResponse(
    UUID id,
    UUID plantId,
    String plantCode,
    String code,
    String name,
    ProductionLineStatus status,
    Integer targetOutputPerHour,
    Instant createdAt,
    Instant updatedAt
) {

    public static ProductionLineResponse from(ProductionLine line) {
        return new ProductionLineResponse(
            line.getId(),
            line.getPlant().getId(),
            line.getPlant().getCode(),
            line.getCode(),
            line.getName(),
            line.getStatus(),
            line.getTargetOutputPerHour(),
            line.getCreatedAt(),
            line.getUpdatedAt()
        );
    }
}
