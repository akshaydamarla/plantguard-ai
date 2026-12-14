package com.plantguard.integration.ai.dto;

/**
 * Wire response from FastAPI {@code POST /ai/extract-notes}.
 */
public record FastApiExtractNotesResponse(
    String asset,
    String symptom,
    String severity
) {
}
