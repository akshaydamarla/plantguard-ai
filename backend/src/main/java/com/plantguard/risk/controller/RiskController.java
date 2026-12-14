package com.plantguard.risk.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.risk.dto.PlantRiskSummaryResponse;
import com.plantguard.risk.dto.RiskAssessmentResponse;
import com.plantguard.risk.service.RiskAssessmentService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for deterministic production risk evaluation and retrieval.
 */
@RestController
@RequestMapping("/api/v1/risk")
public class RiskController {

    private final RiskAssessmentService riskAssessmentService;

    public RiskController(RiskAssessmentService riskAssessmentService) {
        this.riskAssessmentService = riskAssessmentService;
    }

    @PostMapping("/evaluate/machines/{machineId}")
    public ResponseEntity<ApiResponse<RiskAssessmentResponse>> evaluateMachineRisk(@PathVariable UUID machineId) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Machine risk assessed", riskAssessmentService.evaluateMachineRisk(machineId)));
    }

    @PostMapping("/evaluate/lines/{lineId}")
    public ResponseEntity<ApiResponse<RiskAssessmentResponse>> evaluateLineRisk(@PathVariable UUID lineId) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Production line risk assessed", riskAssessmentService.evaluateLineRisk(lineId)));
    }

    @GetMapping("/assessments")
    public ResponseEntity<ApiResponse<List<RiskAssessmentResponse>>> getAssessments(
        @RequestParam(required = false) UUID plantId,
        @RequestParam(required = false) UUID productionLineId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(riskAssessmentService.getAssessments(plantId, productionLineId)));
    }

    @GetMapping("/assessments/{id}")
    public ResponseEntity<ApiResponse<RiskAssessmentResponse>> getAssessmentById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(riskAssessmentService.getAssessmentById(id)));
    }

    @GetMapping("/plants/{plantId}/summary")
    public ResponseEntity<ApiResponse<PlantRiskSummaryResponse>> getPlantRiskSummary(@PathVariable UUID plantId) {
        return ResponseEntity.ok(ApiResponse.ok(riskAssessmentService.getPlantRiskSummary(plantId)));
    }
}
