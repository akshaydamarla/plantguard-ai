package com.plantguard.production.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.production.dto.AllocateOrderMaterialRequest;
import com.plantguard.production.dto.CreateProductionOrderRequest;
import com.plantguard.production.dto.ProductionOrderMaterialResponse;
import com.plantguard.production.dto.ProductionOrderResponse;
import com.plantguard.production.dto.UpdateProductionOrderRequest;
import com.plantguard.production.service.ProductionOrderService;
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
 * REST endpoints for production orders and material allocations.
 */
@RestController
@RequestMapping("/api/v1/production-orders")
public class ProductionOrderController {

    private final ProductionOrderService productionOrderService;

    public ProductionOrderController(ProductionOrderService productionOrderService) {
        this.productionOrderService = productionOrderService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductionOrderResponse>> createOrder(
        @Valid @RequestBody CreateProductionOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Production order created", productionOrderService.createOrder(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductionOrderResponse>>> getOrders(
        @RequestParam(required = false) UUID plantId,
        @RequestParam(required = false) UUID productionLineId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productionOrderService.getOrders(plantId, productionLineId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductionOrderResponse>> getOrderById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(productionOrderService.getOrderById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductionOrderResponse>> updateOrder(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateProductionOrderRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Production order updated", productionOrderService.updateOrder(id, request)));
    }

    @PostMapping("/{orderId}/materials")
    public ResponseEntity<ApiResponse<ProductionOrderMaterialResponse>> addOrderMaterial(
        @PathVariable UUID orderId,
        @Valid @RequestBody AllocateOrderMaterialRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Material allocated to order", productionOrderService.addOrderMaterial(orderId, request)));
    }

    @GetMapping("/{orderId}/materials")
    public ResponseEntity<ApiResponse<List<ProductionOrderMaterialResponse>>> getOrderMaterials(
        @PathVariable UUID orderId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productionOrderService.getOrderMaterials(orderId)));
    }
}
