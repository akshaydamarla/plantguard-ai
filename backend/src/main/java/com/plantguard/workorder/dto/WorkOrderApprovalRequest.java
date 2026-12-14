package com.plantguard.workorder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkOrderApprovalRequest(
    @NotNull(message = "approved flag is required")
    Boolean approved,
    @NotBlank(message = "managerName is required")
    @Size(max = 120)
    String managerName
) {
}
