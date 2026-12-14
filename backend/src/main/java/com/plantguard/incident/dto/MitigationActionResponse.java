package com.plantguard.incident.dto;

import com.plantguard.incident.entity.ApprovalStatus;
import com.plantguard.incident.entity.MitigationAction;
import com.plantguard.incident.entity.MitigationSource;
import java.time.Instant;
import java.util.UUID;

public record MitigationActionResponse(
    UUID id,
    UUID incidentId,
    String actionTitle,
    String actionDescription,
    MitigationSource source,
    ApprovalStatus approvalStatus,
    String decidedBy,
    String decisionNotes,
    Instant decidedAt,
    boolean executed,
    Instant createdAt
) {

    public static MitigationActionResponse from(MitigationAction action) {
        return new MitigationActionResponse(
            action.getId(),
            action.getIncident().getId(),
            action.getActionTitle(),
            action.getActionDescription(),
            action.getSource(),
            action.getApprovalStatus(),
            action.getDecidedBy(),
            action.getDecisionNotes(),
            action.getDecidedAt(),
            action.isExecuted(),
            action.getCreatedAt()
        );
    }
}
