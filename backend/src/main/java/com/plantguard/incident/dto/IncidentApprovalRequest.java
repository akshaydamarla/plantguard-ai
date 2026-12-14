package com.plantguard.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record IncidentApprovalRequest(
    @NotNull(message = "approved flag is required")
    Boolean approved,
    UUID mitigationActionId,
    @NotBlank(message = "managerName is required")
    @Size(max = 120)
    String managerName,
    String notes
) {
}
