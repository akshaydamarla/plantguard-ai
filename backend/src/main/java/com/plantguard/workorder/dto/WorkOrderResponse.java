package com.plantguard.workorder.dto;

import com.plantguard.workorder.entity.WorkOrder;
import com.plantguard.workorder.entity.WorkOrderStatus;
import java.time.Instant;
import java.util.UUID;

public record WorkOrderResponse(
    UUID id,
    UUID plantId,
    UUID productionLineId,
    UUID machineId,
    UUID incidentId,
    String orderCode,
    String title,
    String instructions,
    String assignedTo,
    WorkOrderStatus status,
    String approvedBy,
    Instant approvedAt,
    Instant startedAt,
    Instant completedAt,
    String completionNotes,
    Instant createdAt,
    Instant updatedAt
) {

    public static WorkOrderResponse from(WorkOrder workOrder) {
        return new WorkOrderResponse(
            workOrder.getId(),
            workOrder.getPlant().getId(),
            workOrder.getProductionLine().getId(),
            workOrder.getMachine() == null ? null : workOrder.getMachine().getId(),
            workOrder.getIncident().getId(),
            workOrder.getOrderCode(),
            workOrder.getTitle(),
            workOrder.getInstructions(),
            workOrder.getAssignedTo(),
            workOrder.getStatus(),
            workOrder.getApprovedBy(),
            workOrder.getApprovedAt(),
            workOrder.getStartedAt(),
            workOrder.getCompletedAt(),
            workOrder.getCompletionNotes(),
            workOrder.getCreatedAt(),
            workOrder.getUpdatedAt()
        );
    }
}
