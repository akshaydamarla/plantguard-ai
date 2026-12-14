package com.plantguard.plant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for registering a manufacturing plant.
 */
public record CreatePlantRequest(
    @NotBlank(message = "Plant code is required")
    @Size(max = 50, message = "Plant code must not exceed 50 characters")
    String code,

    @NotBlank(message = "Plant name is required")
    @Size(max = 150, message = "Plant name must not exceed 150 characters")
    String name,

    @Size(max = 255, message = "Location must not exceed 255 characters")
    String location,

    @Size(max = 60, message = "Timezone must not exceed 60 characters")
    String timezone
) {
}
