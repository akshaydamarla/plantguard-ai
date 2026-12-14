package com.plantguard.integration.ai.dto;

/**
 * Wire request to FastAPI {@code POST /ai/extract-notes}.
 * {@code line_id} is sent as a UUID string (Python schema must accept {@code str | int}).
 */
public record FastApiExtractNotesRequest(
    String line_id,
    String shift,
    String note_text
) {
}
