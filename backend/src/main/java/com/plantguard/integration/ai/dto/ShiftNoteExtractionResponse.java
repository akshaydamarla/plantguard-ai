package com.plantguard.integration.ai.dto;

import com.plantguard.integration.ai.entity.ShiftNoteExtraction;
import java.time.Instant;
import java.util.UUID;

public record ShiftNoteExtractionResponse(
    UUID id,
    UUID shiftNoteId,
    String asset,
    String symptom,
    String severity,
    Instant extractedAt
) {

    public static ShiftNoteExtractionResponse from(ShiftNoteExtraction extraction) {
        return new ShiftNoteExtractionResponse(
            extraction.getId(),
            extraction.getShiftNote().getId(),
            extraction.getExtractedAsset(),
            extraction.getExtractedSymptom(),
            extraction.getExtractedSeverity(),
            extraction.getExtractedAt()
        );
    }
}
