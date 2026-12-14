package com.plantguard.workorder.repository;

import com.plantguard.workorder.entity.WorkOrder;
import com.plantguard.workorder.entity.WorkOrderStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, UUID> {

    boolean existsByOrderCode(String orderCode);

    List<WorkOrder> findByIncidentIdOrderByCreatedAtDesc(UUID incidentId);

    List<WorkOrder> findByStatusOrderByCreatedAtDesc(WorkOrderStatus status);
}
