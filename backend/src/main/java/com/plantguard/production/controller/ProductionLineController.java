package com.plantguard.production.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.production.dto.CreateProductionLineRequest;
import com.plantguard.production.dto.ProductionLineResponse;
import com.plantguard.production.dto.UpdateProductionLineRequest;
import com.plantguard.production.service.ProductionLineService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for managing production lines.
 */
@RestController
@RequestMapping("/api/v1/production-lines")
public class ProductionLineController {

    private final ProductionLineService productionLineService;

    public ProductionLineController(ProductionLineService productionLineService) {
        this.productionLineService = productionLineService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductionLineResponse>> createProductionLine(
        @Valid @RequestBody CreateProductionLineRequest request
    ) {
        ProductionLineResponse created = productionLineService.createProductionLine(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Production line created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductionLineResponse>>> getProductionLines(
        @RequestParam(required = false) UUID plantId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productionLineService.getProductionLines(plantId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductionLineResponse>> getProductionLineById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(productionLineService.getProductionLineById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductionLineResponse>> updateProductionLine(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateProductionLineRequest request
    ) {
        ProductionLineResponse updated = productionLineService.updateProductionLine(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Production line updated successfully", updated));
    }
}
