package com.plantguard.workorder.dto;

import jakarta.validation.constraints.NotBlank;

public record CompleteWorkOrderRequest(
    @NotBlank(message = "completionNotes is required")
    String completionNotes
) {
}
