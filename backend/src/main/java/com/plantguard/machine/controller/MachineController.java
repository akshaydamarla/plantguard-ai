package com.plantguard.machine.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.machine.dto.CreateMachineRequest;
import com.plantguard.machine.dto.MachineResponse;
import com.plantguard.machine.dto.UpdateMachineRequest;
import com.plantguard.machine.service.MachineService;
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
 * REST endpoints for managing plant machines.
 */
@RestController
@RequestMapping("/api/v1/machines")
public class MachineController {

    private final MachineService machineService;

    public MachineController(MachineService machineService) {
        this.machineService = machineService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MachineResponse>> createMachine(
        @Valid @RequestBody CreateMachineRequest request
    ) {
        MachineResponse created = machineService.createMachine(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Machine created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MachineResponse>>> getMachines(
        @RequestParam(required = false) UUID productionLineId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(machineService.getMachines(productionLineId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MachineResponse>> getMachineById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(machineService.getMachineById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MachineResponse>> updateMachine(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateMachineRequest request
    ) {
        MachineResponse updated = machineService.updateMachine(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Machine updated successfully", updated));
    }
}
