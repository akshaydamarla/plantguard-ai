package com.plantguard.integration.ai.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.integration.ai.dto.IncidentPlaybookResponse;
import com.plantguard.integration.ai.dto.ShiftNoteExtractionResponse;
import com.plantguard.integration.ai.service.AIService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints triggering advisory AI workflows for shift notes and incidents.
 */
@RestController
@RequestMapping("/api/v1/ai")
public class AIController {

    private final AIService aiService;

    public AIController(AIService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/shift-notes/{noteId}/extract")
    public ResponseEntity<ApiResponse<ShiftNoteExtractionResponse>> extractShiftNote(@PathVariable UUID noteId) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Shift note extracted", aiService.extractShiftNote(noteId)));
    }

    @PostMapping("/incidents/{incidentId}/playbook")
    public ResponseEntity<ApiResponse<IncidentPlaybookResponse>> generatePlaybook(@PathVariable UUID incidentId) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Advisory incident playbook generated", aiService.generateIncidentPlaybook(incidentId)));
    }

    @GetMapping("/incidents/{incidentId}/playbooks")
    public ResponseEntity<ApiResponse<List<IncidentPlaybookResponse>>> getPlaybooks(@PathVariable UUID incidentId) {
        return ResponseEntity.ok(ApiResponse.ok(aiService.getIncidentPlaybooks(incidentId)));
    }
}
