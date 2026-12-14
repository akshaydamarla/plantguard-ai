package com.plantguard.workorder.service;

import com.plantguard.common.exception.DuplicateResourceException;
import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.incident.entity.Incident;
import com.plantguard.incident.repository.IncidentRepository;
import com.plantguard.realtime.PlantEventType;
import com.plantguard.realtime.PlantRealtimeEvent;
import com.plantguard.workorder.dto.CompleteWorkOrderRequest;
import com.plantguard.workorder.dto.CreateWorkOrderRequest;
import com.plantguard.workorder.dto.WorkOrderApprovalRequest;
import com.plantguard.workorder.dto.WorkOrderResponse;
import com.plantguard.workorder.entity.WorkOrder;
import com.plantguard.workorder.entity.WorkOrderStatus;
import com.plantguard.workorder.repository.WorkOrderRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages maintenance/operational work orders and enforces manager approval before execution.
 */
@Service
@Transactional(readOnly = true)
public class WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final IncidentRepository incidentRepository;
    private final ApplicationEventPublisher eventPublisher;

    public WorkOrderService(
        WorkOrderRepository workOrderRepository,
        IncidentRepository incidentRepository,
        ApplicationEventPublisher eventPublisher
    ) {
        this.workOrderRepository = workOrderRepository;
        this.incidentRepository = incidentRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public WorkOrderResponse createWorkOrder(CreateWorkOrderRequest request) {
        String code = request.orderCode().trim();
        if (workOrderRepository.existsByOrderCode(code)) {
            throw new DuplicateResourceException("Work order already exists with code: " + code);
        }
        Incident incident = incidentRepository.findById(request.incidentId())
            .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + request.incidentId()));

        WorkOrder order = new WorkOrder(
            incident.getPlant(),
            incident.getProductionLine(),
            incident.getMachine(),
            incident,
            code,
            request.title().trim(),
            request.instructions().trim(),
            request.assignedTo() == null ? null : request.assignedTo().trim()
        );
        WorkOrder saved = workOrderRepository.save(order);
        publishWorkOrderEvent(saved);
        return WorkOrderResponse.from(saved);
    }

    @Transactional
    public WorkOrderResponse decideApproval(UUID id, WorkOrderApprovalRequest request) {
        WorkOrder order = findWorkOrder(id);
        if (order.getStatus() != WorkOrderStatus.PENDING_APPROVAL) {
            throw new InvalidRequestException(
                "Only PENDING_APPROVAL work orders can be approved or rejected; current status is " + order.getStatus()
            );
        }
        order.setApprovedBy(request.managerName().trim());
        order.setApprovedAt(Instant.now());
        order.setStatus(Boolean.TRUE.equals(request.approved())
            ? WorkOrderStatus.APPROVED
            : WorkOrderStatus.REJECTED);
        WorkOrder saved = workOrderRepository.save(order);
        publishWorkOrderEvent(saved);
        return WorkOrderResponse.from(saved);
    }

    @Transactional
    public WorkOrderResponse startWorkOrder(UUID id) {
        WorkOrder order = findWorkOrder(id);
        if (order.getStatus() != WorkOrderStatus.APPROVED) {
            throw new InvalidRequestException(
                "Work order must be APPROVED by a manager before execution; current status is " + order.getStatus()
            );
        }
        order.setStatus(WorkOrderStatus.IN_PROGRESS);
        order.setStartedAt(Instant.now());
        WorkOrder saved = workOrderRepository.save(order);
        publishWorkOrderEvent(saved);
        return WorkOrderResponse.from(saved);
    }

    @Transactional
    public WorkOrderResponse completeWorkOrder(UUID id, CompleteWorkOrderRequest request) {
        WorkOrder order = findWorkOrder(id);
        if (order.getStatus() != WorkOrderStatus.IN_PROGRESS) {
            throw new InvalidRequestException(
                "Work order must be IN_PROGRESS before completion; current status is " + order.getStatus()
            );
        }
        order.setStatus(WorkOrderStatus.COMPLETED);
        order.setCompletedAt(Instant.now());
        order.setCompletionNotes(request.completionNotes().trim());
        WorkOrder saved = workOrderRepository.save(order);
        publishWorkOrderEvent(saved);
        return WorkOrderResponse.from(saved);
    }

    private void publishWorkOrderEvent(WorkOrder order) {
        eventPublisher.publishEvent(PlantRealtimeEvent.of(
            PlantEventType.WORK_ORDER_UPDATED,
            order.getPlant().getId(),
            order.getId(),
            order.getIncident().getSeverity().name(),
            "Work order " + order.getOrderCode() + " is " + order.getStatus(),
            Map.of("status", order.getStatus().name(), "orderCode", order.getOrderCode())
        ));
    }

    public List<WorkOrderResponse> getWorkOrders(UUID incidentId, WorkOrderStatus status) {
        List<WorkOrder> orders;
        if (incidentId != null) {
            orders = workOrderRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId);
        } else if (status != null) {
            orders = workOrderRepository.findByStatusOrderByCreatedAtDesc(status);
        } else {
            orders = workOrderRepository.findAll();
        }
        return orders.stream().map(WorkOrderResponse::from).toList();
    }

    public WorkOrderResponse getWorkOrderById(UUID id) {
        return WorkOrderResponse.from(findWorkOrder(id));
    }

    private WorkOrder findWorkOrder(UUID id) {
        return workOrderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Work order not found with id: " + id));
    }
}
