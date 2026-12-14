package com.plantguard.integration.ai.dto;

/**
 * Wire request to FastAPI {@code POST /ai/generate-playbook}.
 * {@code incident_id} is sent as a UUID string (Python schema must accept {@code str | int}).
 */
public record FastApiPlaybookRequest(
    String incident_id,
    String asset,
    String severity,
    String symptom,
    String production_impact,
    String maintenance_history
) {
}
