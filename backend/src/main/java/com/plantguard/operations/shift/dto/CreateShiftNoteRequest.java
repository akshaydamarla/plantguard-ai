package com.plantguard.operations.shift.dto;

import com.plantguard.operations.shift.entity.ShiftNoteSourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Request payload for recording an operator or supervisor shift note.
 */
public record CreateShiftNoteRequest(
    UUID productionLineId,

    UUID machineId,

    @Size(max = 120, message = "authorReference must not exceed 120 characters")
    String authorReference,

    @NotBlank(message = "noteText is required")
    String noteText,

    @PastOrPresent(message = "notedAt cannot be in the future")
    Instant notedAt,

    ShiftNoteSourceType sourceType,

    Map<String, Object> rawPayload
) {
}
