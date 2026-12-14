package com.plantguard.incident.dto;

import com.plantguard.incident.entity.IncidentHistory;
import java.time.Instant;
import java.util.UUID;

public record IncidentHistoryResponse(
    UUID id,
    UUID incidentId,
    String fromStatus,
    String toStatus,
    String actor,
    String eventType,
    String notes,
    Instant occurredAt
) {

    public static IncidentHistoryResponse from(IncidentHistory history) {
        return new IncidentHistoryResponse(
            history.getId(),
            history.getIncident().getId(),
            history.getFromStatus(),
            history.getToStatus(),
            history.getActor(),
            history.getEventType(),
            history.getNotes(),
            history.getOccurredAt()
        );
    }
}
