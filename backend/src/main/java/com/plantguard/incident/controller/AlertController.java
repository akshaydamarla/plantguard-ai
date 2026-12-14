package com.plantguard.incident.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.incident.dto.RiskAlertResponse;
import com.plantguard.incident.entity.AlertStatus;
import com.plantguard.incident.service.RiskAlertService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final RiskAlertService riskAlertService;

    public AlertController(RiskAlertService riskAlertService) {
        this.riskAlertService = riskAlertService;
    }

    @PostMapping("/from-assessment/{assessmentId}")
    public ResponseEntity<ApiResponse<RiskAlertResponse>> createFromAssessment(@PathVariable UUID assessmentId) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Alert created from risk assessment", riskAlertService.createFromAssessment(assessmentId)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<RiskAlertResponse>>> getAlerts(
        @RequestParam(required = false) UUID plantId,
        @RequestParam(required = false) AlertStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(riskAlertService.getAlerts(plantId, status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RiskAlertResponse>> getAlertById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(riskAlertService.getAlertById(id)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<RiskAlertResponse>> updateStatus(
        @PathVariable UUID id,
        @RequestParam AlertStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Alert status updated", riskAlertService.updateAlertStatus(id, status)));
    }
}
