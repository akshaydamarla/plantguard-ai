package com.plantguard.operations.shift.dto;

import com.plantguard.operations.shift.entity.ShiftNote;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import com.plantguard.operations.shift.entity.ShiftNoteSourceType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * API representation of a {@link ShiftNote}.
 */
public record ShiftNoteResponse(
    UUID id,
    UUID shiftId,
    UUID productionLineId,
    UUID machineId,
    String authorReference,
    String noteText,
    Instant notedAt,
    ShiftNoteSourceType sourceType,
    ShiftNoteProcessingStatus processingStatus,
    Map<String, Object> rawPayload,
    Instant createdAt
) {

    public static ShiftNoteResponse from(ShiftNote note) {
        return new ShiftNoteResponse(
            note.getId(),
            note.getShift().getId(),
            note.getProductionLine() == null ? null : note.getProductionLine().getId(),
            note.getMachine() == null ? null : note.getMachine().getId(),
            note.getAuthorReference(),
            note.getNoteText(),
            note.getNotedAt(),
            note.getSourceType(),
            note.getProcessingStatus(),
            note.getRawPayload(),
            note.getCreatedAt()
        );
    }
}
