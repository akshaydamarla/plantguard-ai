package com.plantguard.incident.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.incident.dto.CreateIncidentRequest;
import com.plantguard.incident.dto.CreateMitigationRequest;
import com.plantguard.incident.dto.IncidentApprovalRequest;
import com.plantguard.incident.dto.IncidentHistoryResponse;
import com.plantguard.incident.dto.IncidentResponse;
import com.plantguard.incident.dto.MitigationActionResponse;
import com.plantguard.incident.dto.ResolveIncidentRequest;
import com.plantguard.incident.dto.TriageIncidentRequest;
import com.plantguard.incident.entity.IncidentStatus;
import com.plantguard.incident.service.IncidentService;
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

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<IncidentResponse>> createIncident(
        @Valid @RequestBody CreateIncidentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Incident created", incidentService.createIncident(request)));
    }

    @PostMapping("/from-alert/{alertId}")
    public ResponseEntity<ApiResponse<IncidentResponse>> createFromAlert(
        @PathVariable UUID alertId,
        @RequestParam(required = false) String reportedBy
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Incident created from alert", incidentService.createFromAlert(alertId, reportedBy)));
    }

    @PostMapping("/{id}/triage")
    public ResponseEntity<ApiResponse<IncidentResponse>> triageIncident(
        @PathVariable UUID id,
        @Valid @RequestBody TriageIncidentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident triaged", incidentService.triageIncident(id, request)));
    }

    @PostMapping("/{id}/mitigations")
    public ResponseEntity<ApiResponse<MitigationActionResponse>> addMitigation(
        @PathVariable UUID id,
        @Valid @RequestBody CreateMitigationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Mitigation action proposed", incidentService.addMitigation(id, request)));
    }

    @PostMapping("/{id}/approval")
    public ResponseEntity<ApiResponse<IncidentResponse>> decideApproval(
        @PathVariable UUID id,
        @Valid @RequestBody IncidentApprovalRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Approval decision recorded", incidentService.decideApproval(id, request)));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<ApiResponse<IncidentResponse>> resolveIncident(
        @PathVariable UUID id,
        @Valid @RequestBody ResolveIncidentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident resolved", incidentService.resolveIncident(id, request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<IncidentResponse>>> getIncidents(
        @RequestParam(required = false) UUID plantId,
        @RequestParam(required = false) IncidentStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(incidentService.getIncidents(plantId, status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IncidentResponse>> getIncidentById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(incidentService.getIncidentById(id)));
    }

    @GetMapping("/{id}/mitigations")
    public ResponseEntity<ApiResponse<List<MitigationActionResponse>>> getMitigations(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(incidentService.getMitigations(id)));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<IncidentHistoryResponse>>> getHistory(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(incidentService.getHistory(id)));
    }
}
