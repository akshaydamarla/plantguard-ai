package com.plantguard.operations.shift.dto;

import com.plantguard.operations.shift.entity.ShiftStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/**
 * Request payload for creating a plant work shift.
 */
public record CreateShiftRequest(
    @NotNull(message = "plantId is required")
    UUID plantId,

    @NotBlank(message = "shiftCode is required")
    @Size(max = 30, message = "shiftCode must not exceed 30 characters")
    String shiftCode,

    @NotNull(message = "startsAt is required")
    Instant startsAt,

    @NotNull(message = "endsAt is required")
    Instant endsAt,

    @Size(max = 150, message = "supervisorName must not exceed 150 characters")
    String supervisorName,

    @Min(value = 0, message = "plannedOperatorCount must be 0 or greater")
    Integer plannedOperatorCount,

    @Min(value = 0, message = "actualOperatorCount must be 0 or greater")
    Integer actualOperatorCount,

    ShiftStatus status
) {
}
