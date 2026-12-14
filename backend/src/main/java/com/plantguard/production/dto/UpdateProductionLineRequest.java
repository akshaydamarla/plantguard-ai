package com.plantguard.production.dto;

import com.plantguard.production.entity.ProductionLineStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating a production line.
 */
public record UpdateProductionLineRequest(
    @NotBlank(message = "Production line name is required")
    @Size(max = 150, message = "Production line name must not exceed 150 characters")
    String name,

    @NotNull(message = "Production line status is required")
    ProductionLineStatus status,

    @NotNull(message = "Target output per hour is required")
    @Min(value = 0, message = "Target output per hour must be 0 or greater")
    Integer targetOutputPerHour
) {
}
