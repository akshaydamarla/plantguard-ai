package com.plantguard.simulator.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.simulator.dto.SimulationResultResponse;
import com.plantguard.simulator.dto.SimulationRunRequest;
import com.plantguard.simulator.dto.SimulatorStatusResponse;
import com.plantguard.simulator.service.PlantSimulatorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlled REST endpoints for inspecting and triggering plant simulations.
 */
@RestController
@RequestMapping("/api/v1/simulator")
public class SimulatorController {

    private final PlantSimulatorService plantSimulatorService;

    public SimulatorController(PlantSimulatorService plantSimulatorService) {
        this.plantSimulatorService = plantSimulatorService;
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<SimulatorStatusResponse>> getStatus() {
        return ResponseEntity.ok(ApiResponse.ok(plantSimulatorService.getStatus()));
    }

    @PostMapping("/bootstrap")
    public ResponseEntity<ApiResponse<SimulationResultResponse>> bootstrapDemoTopology() {
        return ResponseEntity.ok(ApiResponse.ok("Demo topology bootstrapped", plantSimulatorService.bootstrapDemoTopology()));
    }

    @PostMapping("/run")
    public ResponseEntity<ApiResponse<SimulationResultResponse>> runSimulation(
        @Valid @RequestBody SimulationRunRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Simulation step completed", plantSimulatorService.runSimulationStep(request)));
    }
}
