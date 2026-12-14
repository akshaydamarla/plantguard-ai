package com.plantguard.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolveIncidentRequest(
    @NotBlank(message = "resolvedBy is required")
    @Size(max = 120)
    String resolvedBy,
    @NotBlank(message = "resolutionNotes is required")
    String resolutionNotes
) {
}
