package com.plantguard.integration.ai.dto;

import java.util.List;

/**
 * Wire response from FastAPI {@code POST /ai/generate-playbook}.
 */
public record FastApiPlaybookResponse(
    String incident_summary,
    List<String> root_cause_hypotheses,
    List<String> what_if_scenarios,
    List<String> mitigation_actions,
    String expected_impact
) {
}
