package com.plantguard.workorder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateWorkOrderRequest(
    @NotNull(message = "incidentId is required")
    UUID incidentId,
    @NotBlank(message = "orderCode is required")
    @Size(max = 80)
    String orderCode,
    @NotBlank(message = "title is required")
    @Size(max = 200)
    String title,
    @NotBlank(message = "instructions is required")
    String instructions,
    @Size(max = 120)
    String assignedTo
) {
}
