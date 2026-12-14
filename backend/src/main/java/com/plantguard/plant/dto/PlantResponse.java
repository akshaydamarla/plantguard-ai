package com.plantguard.plant.dto;

import com.plantguard.plant.entity.Plant;
import java.time.Instant;
import java.util.UUID;

/**
 * Public API representation of a {@link Plant}.
 */
public record PlantResponse(
    UUID id,
    String code,
    String name,
    String location,
    String timezone,
    Instant createdAt,
    Instant updatedAt
) {

    public static PlantResponse from(Plant plant) {
        return new PlantResponse(
            plant.getId(),
            plant.getCode(),
            plant.getName(),
            plant.getLocation(),
            plant.getTimezone(),
            plant.getCreatedAt(),
            plant.getUpdatedAt()
        );
    }
}
