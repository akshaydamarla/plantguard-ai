package com.plantguard.operations.quality.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.operations.quality.dto.CreateQualityInspectionRequest;
import com.plantguard.operations.quality.dto.QualityInspectionResponse;
import com.plantguard.operations.quality.service.QualityInspectionService;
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
 * REST endpoints for quality inspections.
 */
@RestController
@RequestMapping("/api/v1/quality-inspections")
public class QualityInspectionController {

    private final QualityInspectionService qualityInspectionService;

    public QualityInspectionController(QualityInspectionService qualityInspectionService) {
        this.qualityInspectionService = qualityInspectionService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<QualityInspectionResponse>> createInspection(
        @Valid @RequestBody CreateQualityInspectionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Quality inspection recorded", qualityInspectionService.createInspection(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<QualityInspectionResponse>>> getInspections(
        @RequestParam(required = false) UUID productionLineId,
        @RequestParam(required = false) UUID machineId,
        @RequestParam(required = false) UUID productionOrderId
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(qualityInspectionService.getInspections(productionLineId, machineId, productionOrderId))
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<QualityInspectionResponse>> getInspectionById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(qualityInspectionService.getInspectionById(id)));
    }
}
