package com.plantguard.realtime.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.plantguard.realtime.PlantEventType;
import com.plantguard.realtime.PlantRealtimeEvent;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class SseEmitterServiceTest {

    @Test
    void filtersEventsByPlantAndRemovesDisconnectedEmitters() throws Exception {
        UUID plantA = UUID.randomUUID();
        UUID plantB = UUID.randomUUID();

        SseEmitter emitterA = mock(SseEmitter.class);
        SseEmitter emitterB = mock(SseEmitter.class);

        SseEmitterService service = new SseEmitterService() {
            private int count = 0;

            @Override
            protected SseEmitter createEmitter(long timeoutMs) {
                return count++ == 0 ? emitterA : emitterB;
            }
        };

        service.subscribe(plantA);
        service.subscribe(plantB);
        assertThat(service.getActiveSubscriberCount()).isEqualTo(2);

        // Broadcast to plantA: emitterA gets initial CONNECTED + ALERT_CREATED = 2 sends; emitterB stays at 1 send
        service.broadcast(PlantRealtimeEvent.of(
            PlantEventType.ALERT_CREATED, plantA, UUID.randomUUID(), "HIGH", "Alert A", Map.of()
        ));
        verify(emitterA, times(2)).send(any(SseEmitter.SseEventBuilder.class));
        verify(emitterB, times(1)).send(any(SseEmitter.SseEventBuilder.class));

        // Simulate emitterB disconnecting with IOException on next send
        doThrow(new IOException("Broken pipe")).when(emitterB).send(any(SseEmitter.SseEventBuilder.class));
        service.broadcast(PlantRealtimeEvent.of(
            PlantEventType.INCIDENT_CREATED, plantB, UUID.randomUUID(), "CRITICAL", "Incident B", Map.of()
        ));

        assertThat(service.getActiveSubscriberCount()).isEqualTo(1);
    }
}
