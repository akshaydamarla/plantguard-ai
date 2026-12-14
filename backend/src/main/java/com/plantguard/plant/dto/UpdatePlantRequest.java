package com.plantguard.plant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating an existing manufacturing plant.
 */
public record UpdatePlantRequest(
    @NotBlank(message = "Plant name is required")
    @Size(max = 150, message = "Plant name must not exceed 150 characters")
    String name,

    @Size(max = 255, message = "Location must not exceed 255 characters")
    String location,

    @NotBlank(message = "Timezone is required")
    @Size(max = 60, message = "Timezone must not exceed 60 characters")
    String timezone
) {
}
