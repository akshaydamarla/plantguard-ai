package com.plantguard.realtime.service;

import com.plantguard.realtime.PlantEventType;
import com.plantguard.realtime.PlantRealtimeEvent;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Manages active SSE client connections and broadcasts operational events without leaking disconnected emitters.
 */
@Service
public class SseEmitterService {

    private static final Logger log = LoggerFactory.getLogger(SseEmitterService.class);
    private static final long DEFAULT_TIMEOUT_MS = 30 * 60 * 1000L;

    private final Map<UUID, Subscription> subscriptions = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID plantId) {
        UUID subscriptionId = UUID.randomUUID();
        SseEmitter emitter = createEmitter(DEFAULT_TIMEOUT_MS);
        subscriptions.put(subscriptionId, new Subscription(plantId, emitter));

        emitter.onCompletion(() -> subscriptions.remove(subscriptionId));
        emitter.onTimeout(() -> {
            subscriptions.remove(subscriptionId);
            emitter.complete();
        });
        emitter.onError(ex -> subscriptions.remove(subscriptionId));

        sendToEmitter(subscriptionId, emitter, PlantRealtimeEvent.of(
            PlantEventType.CONNECTED,
            plantId,
            subscriptionId,
            "INFO",
            "Subscribed to PlantGuard real-time stream",
            Map.of("subscriptionId", subscriptionId.toString())
        ));
        return emitter;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPlantEvent(PlantRealtimeEvent event) {
        broadcast(event);
    }

    public void broadcast(PlantRealtimeEvent event) {
        subscriptions.forEach((id, sub) -> {
            if (sub.plantId() == null || sub.plantId().equals(event.plantId())) {
                sendToEmitter(id, sub.emitter(), event);
            }
        });
    }

    public int getActiveSubscriberCount() {
        return subscriptions.size();
    }

    protected SseEmitter createEmitter(long timeoutMs) {
        return new SseEmitter(timeoutMs);
    }

    private void sendToEmitter(UUID subscriptionId, SseEmitter emitter, PlantRealtimeEvent event) {
        try {
            emitter.send(
                SseEmitter.event()
                    .id(event.eventId().toString())
                    .name(event.eventType().name())
                    .data(event, MediaType.APPLICATION_JSON)
            );
        } catch (IOException | IllegalStateException ex) {
            log.debug("Removing disconnected SSE subscriber {}: {}", subscriptionId, ex.getMessage());
            subscriptions.remove(subscriptionId);
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // Emitter already closed.
            }
        }
    }

    private record Subscription(UUID plantId, SseEmitter emitter) {
    }
}
