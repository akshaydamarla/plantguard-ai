package com.plantguard.workorder.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.incident.entity.Incident;
import com.plantguard.incident.repository.IncidentRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.workorder.entity.WorkOrder;
import com.plantguard.workorder.repository.WorkOrderRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class WorkOrderServiceTest {

    @Mock private WorkOrderRepository workOrderRepository;
    @Mock private IncidentRepository incidentRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private WorkOrderService workOrderService;

    @Test
    void startWorkOrderRejectsUnapprovedWorkOrder() {
        UUID orderId = UUID.randomUUID();
        Plant plant = new Plant("PLT-1", "Plant", "Pune", "UTC");
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line", ProductionLineStatus.AT_RISK, 100);
        Incident incident = new Incident(plant, line, null, null, "Bearing wear", "High vib", RiskSeverity.HIGH);
        WorkOrder workOrder = new WorkOrder(plant, line, null, incident, "WO-1", "Replace bearing", "Swap spindle", "Maint-1");
        ReflectionTestUtils.setField(workOrder, "id", orderId);

        when(workOrderRepository.findById(orderId)).thenReturn(Optional.of(workOrder));

        assertThatThrownBy(() -> workOrderService.startWorkOrder(orderId))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("APPROVED");
    }
}
