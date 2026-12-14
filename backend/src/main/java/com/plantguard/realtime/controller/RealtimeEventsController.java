package com.plantguard.realtime.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.realtime.service.SseEmitterService;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Server-Sent Events (SSE) endpoint for real-time plant risk, alert, incident, and work-order updates.
 */
@RestController
@RequestMapping("/api/v1/events")
public class RealtimeEventsController {

    private final SseEmitterService sseEmitterService;

    public RealtimeEventsController(SseEmitterService sseEmitterService) {
        this.sseEmitterService = sseEmitterService;
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents(@RequestParam(required = false) UUID plantId) {
        return sseEmitterService.subscribe(plantId);
    }

    @GetMapping("/subscribers/count")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> getSubscriberCount() {
        return ResponseEntity.ok(
            ApiResponse.ok(Map.of("activeSubscribers", sseEmitterService.getActiveSubscriberCount()))
        );
    }
}
