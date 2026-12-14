package com.plantguard.plant.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.plant.dto.CreatePlantRequest;
import com.plantguard.plant.dto.PlantResponse;
import com.plantguard.plant.dto.UpdatePlantRequest;
import com.plantguard.plant.service.PlantService;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for managing manufacturing plants.
 */
@RestController
@RequestMapping("/api/v1/plants")
public class PlantController {

    private final PlantService plantService;

    public PlantController(PlantService plantService) {
        this.plantService = plantService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PlantResponse>> createPlant(
        @Valid @RequestBody CreatePlantRequest request
    ) {
        PlantResponse created = plantService.createPlant(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Plant created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PlantResponse>>> getAllPlants() {
        return ResponseEntity.ok(ApiResponse.ok(plantService.getAllPlants()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PlantResponse>> getPlantById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(plantService.getPlantById(id)));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<ApiResponse<PlantResponse>> getPlantByCode(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok(plantService.getPlantByCode(code)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<PlantResponse>> updatePlant(
        @PathVariable UUID id,
        @Valid @RequestBody UpdatePlantRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Plant updated successfully", plantService.updatePlant(id, request)));
    }
}
