package com.plantguard.telemetry.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.dto.TelemetryResponse;
import com.plantguard.telemetry.service.TelemetryService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for ingesting and querying machine telemetry readings.
 */
@RestController
@RequestMapping("/api/v1/telemetry")
public class TelemetryController {

    private final TelemetryService telemetryService;

    public TelemetryController(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TelemetryResponse>> ingestTelemetry(
        @Valid @RequestBody TelemetryIngestionRequest request
    ) {
        TelemetryResponse created = telemetryService.ingestTelemetry(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Telemetry ingested successfully", created));
    }

    @GetMapping("/machines/{machineId}")
    public ResponseEntity<ApiResponse<List<TelemetryResponse>>> getRecentTelemetry(
        @PathVariable UUID machineId,
        @RequestParam(required = false) Integer limit
    ) {
        return ResponseEntity.ok(ApiResponse.ok(telemetryService.getRecentTelemetry(machineId, limit)));
    }
}
