package com.plantguard.production.dto;

import com.plantguard.production.entity.ProductionLineStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Request payload for creating a production line under a plant.
 */
public record CreateProductionLineRequest(
    @NotNull(message = "Plant ID is required")
    UUID plantId,

    @NotBlank(message = "Production line code is required")
    @Size(max = 50, message = "Production line code must not exceed 50 characters")
    String code,

    @NotBlank(message = "Production line name is required")
    @Size(max = 150, message = "Production line name must not exceed 150 characters")
    String name,

    ProductionLineStatus status,

    @Min(value = 0, message = "Target output per hour must be 0 or greater")
    Integer targetOutputPerHour
) {
}
