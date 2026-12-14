package com.plantguard.incident.dto;

import com.plantguard.risk.entity.RiskSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateIncidentRequest(
    @NotNull(message = "productionLineId is required")
    UUID productionLineId,
    UUID machineId,
    UUID riskAlertId,
    @NotBlank(message = "title is required")
    @Size(max = 200)
    String title,
    @NotBlank(message = "description is required")
    String description,
    @NotNull(message = "severity is required")
    RiskSeverity severity,
    @Size(max = 120)
    String reportedBy
) {
}
