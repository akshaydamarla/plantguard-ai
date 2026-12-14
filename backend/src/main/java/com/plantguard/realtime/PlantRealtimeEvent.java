package com.plantguard.realtime;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Structured real-time event payload broadcast over Server-Sent Events (SSE).
 */
public record PlantRealtimeEvent(
    UUID eventId,
    PlantEventType eventType,
    UUID plantId,
    UUID entityId,
    String severity,
    String summary,
    Map<String, Object> metadata,
    Instant occurredAt
) {

    public static PlantRealtimeEvent of(
        PlantEventType eventType,
        UUID plantId,
        UUID entityId,
        String severity,
        String summary,
        Map<String, Object> metadata
    ) {
        return new PlantRealtimeEvent(
            UUID.randomUUID(),
            eventType,
            plantId,
            entityId,
            severity,
            summary,
            metadata == null ? Map.of() : metadata,
            Instant.now()
        );
    }
}
