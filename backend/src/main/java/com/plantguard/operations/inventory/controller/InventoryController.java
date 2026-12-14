package com.plantguard.operations.inventory.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.operations.inventory.dto.CreateInventoryItemRequest;
import com.plantguard.operations.inventory.dto.InventoryItemResponse;
import com.plantguard.operations.inventory.dto.UpdateInventoryItemRequest;
import com.plantguard.operations.inventory.service.InventoryService;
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
 * REST endpoints for managing plant inventory items.
 */
@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<InventoryItemResponse>> createInventoryItem(
        @Valid @RequestBody CreateInventoryItemRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Inventory item created", inventoryService.createInventoryItem(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<InventoryItemResponse>>> getInventoryItems(
        @RequestParam(required = false) UUID plantId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getInventoryItems(plantId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> getInventoryItemById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getInventoryItemById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> updateInventoryItem(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateInventoryItemRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Inventory item updated", inventoryService.updateInventoryItem(id, request)));
    }
}
