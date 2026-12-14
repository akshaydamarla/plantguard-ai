package com.plantguard.integration.ai.dto;

import com.plantguard.integration.ai.entity.IncidentAiPlaybook;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IncidentPlaybookResponse(
    UUID id,
    UUID incidentId,
    String incidentSummary,
    List<String> rootCauseHypotheses,
    List<String> whatIfScenarios,
    List<String> mitigationActions,
    String expectedImpact,
    boolean advisoryOnly,
    Instant generatedAt
) {

    public static IncidentPlaybookResponse from(IncidentAiPlaybook playbook) {
        return new IncidentPlaybookResponse(
            playbook.getId(),
            playbook.getIncident().getId(),
            playbook.getIncidentSummary(),
            playbook.getRootCauseHypotheses(),
            playbook.getWhatIfScenarios(),
            playbook.getMitigationActions(),
            playbook.getExpectedImpact(),
            playbook.isAdvisoryOnly(),
            playbook.getGeneratedAt()
        );
    }
}
