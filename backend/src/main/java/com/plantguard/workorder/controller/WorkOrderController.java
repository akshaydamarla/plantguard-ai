package com.plantguard.workorder.controller;

import com.plantguard.common.response.ApiResponse;
import com.plantguard.workorder.dto.CompleteWorkOrderRequest;
import com.plantguard.workorder.dto.CreateWorkOrderRequest;
import com.plantguard.workorder.dto.WorkOrderApprovalRequest;
import com.plantguard.workorder.dto.WorkOrderResponse;
import com.plantguard.workorder.entity.WorkOrderStatus;
import com.plantguard.workorder.service.WorkOrderService;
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
@RequestMapping("/api/v1/work-orders")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    public WorkOrderController(WorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WorkOrderResponse>> createWorkOrder(
        @Valid @RequestBody CreateWorkOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Work order created", workOrderService.createWorkOrder(request)));
    }

    @PostMapping("/{id}/approval")
    public ResponseEntity<ApiResponse<WorkOrderResponse>> decideApproval(
        @PathVariable UUID id,
        @Valid @RequestBody WorkOrderApprovalRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Work order approval recorded", workOrderService.decideApproval(id, request)));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<WorkOrderResponse>> startWorkOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Work order started", workOrderService.startWorkOrder(id)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<WorkOrderResponse>> completeWorkOrder(
        @PathVariable UUID id,
        @Valid @RequestBody CompleteWorkOrderRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Work order completed", workOrderService.completeWorkOrder(id, request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<WorkOrderResponse>>> getWorkOrders(
        @RequestParam(required = false) UUID incidentId,
        @RequestParam(required = false) WorkOrderStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(workOrderService.getWorkOrders(incidentId, status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WorkOrderResponse>> getWorkOrderById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(workOrderService.getWorkOrderById(id)));
    }
}
