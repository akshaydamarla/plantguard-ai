package com.plantguard.incident.dto;

import com.plantguard.risk.entity.RiskSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TriageIncidentRequest(
    @NotBlank(message = "assignedTo is required")
    @Size(max = 120)
    String assignedTo,
    @NotBlank(message = "investigationNotes is required")
    String investigationNotes,
    RiskSeverity severity,
    @NotBlank(message = "actor is required")
    @Size(max = 120)
    String actor
) {
}
