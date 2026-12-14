package com.plantguard.incident.dto;

import com.plantguard.incident.entity.MitigationSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateMitigationRequest(
    @NotBlank(message = "actionTitle is required")
    @Size(max = 200)
    String actionTitle,
    @NotBlank(message = "actionDescription is required")
    String actionDescription,
    MitigationSource source,
    @Size(max = 120)
    String submittedBy
) {
}
