package com.plantguard.operations;

import static org.assertj.core.api.Assertions.assertThat;

import com.plantguard.machine.dto.CreateMachineRequest;
import com.plantguard.machine.dto.MachineResponse;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.service.MachineService;
import com.plantguard.operations.inventory.dto.CreateInventoryItemRequest;
import com.plantguard.operations.inventory.dto.InventoryItemResponse;
import com.plantguard.operations.inventory.service.InventoryService;
import com.plantguard.operations.quality.dto.CreateQualityInspectionRequest;
import com.plantguard.operations.quality.dto.QualityInspectionResponse;
import com.plantguard.operations.quality.entity.InspectionResult;
import com.plantguard.operations.quality.service.QualityInspectionService;
import com.plantguard.operations.shift.dto.CreateShiftAssignmentRequest;
import com.plantguard.operations.shift.dto.CreateShiftNoteRequest;
import com.plantguard.operations.shift.dto.CreateShiftRequest;
import com.plantguard.operations.shift.dto.ShiftNoteResponse;
import com.plantguard.operations.shift.dto.ShiftResponse;
import com.plantguard.operations.shift.entity.AttendanceStatus;
import com.plantguard.operations.shift.entity.ShiftNoteProcessingStatus;
import com.plantguard.operations.shift.entity.ShiftNoteSourceType;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.operations.shift.service.ShiftService;
import com.plantguard.plant.dto.CreatePlantRequest;
import com.plantguard.plant.dto.PlantResponse;
import com.plantguard.plant.service.PlantService;
import com.plantguard.production.dto.AllocateOrderMaterialRequest;
import com.plantguard.production.dto.CreateProductionLineRequest;
import com.plantguard.production.dto.CreateProductionOrderRequest;
import com.plantguard.production.dto.ProductionLineResponse;
import com.plantguard.production.dto.ProductionOrderMaterialResponse;
import com.plantguard.production.dto.ProductionOrderResponse;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.service.ProductionLineService;
import com.plantguard.production.service.ProductionOrderService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class OperationalDomainPersistenceIntegrationTest {

    @Autowired
    private PlantService plantService;
    @Autowired
    private ProductionLineService productionLineService;
    @Autowired
    private MachineService machineService;
    @Autowired
    private ShiftService shiftService;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private ProductionOrderService productionOrderService;
    @Autowired
    private QualityInspectionService qualityInspectionService;

    @Test
    void persistsFullV3OperationalWorkflowInPostgres() {
        PlantResponse plant = plantService.createPlant(
            new CreatePlantRequest("PLT-OPS-1", "Ops Test Plant", "Pune", "Asia/Kolkata")
        );
        ProductionLineResponse line = productionLineService.createProductionLine(
            new CreateProductionLineRequest(plant.id(), "LINE-OPS-1", "CNC Line", ProductionLineStatus.RUNNING, 100)
        );
        MachineResponse machine = machineService.createMachine(
            new CreateMachineRequest(line.id(), "M-OPS-1", "CNC 101", "CNC", MachineStatus.RUNNING, (short) 4)
        );

        Instant shiftStart = Instant.now().minusSeconds(3600);
        Instant shiftEnd = shiftStart.plusSeconds(28800);
        ShiftResponse shift = shiftService.createShift(new CreateShiftRequest(
            plant.id(), "MORNING", shiftStart, shiftEnd, "Anita", 8, 7, ShiftStatus.ACTIVE
        ));
        shiftService.addAssignment(shift.id(), new CreateShiftAssignmentRequest(
            line.id(), "OP-101", "CNC_OPERATOR", "L3", AttendanceStatus.PRESENT
        ));
        ShiftNoteResponse note = shiftService.addShiftNote(shift.id(), new CreateShiftNoteRequest(
            line.id(), machine.id(), "OP-101",
            "CNC machine 101 is vibrating unusually.", Instant.now().minusSeconds(60),
            ShiftNoteSourceType.MANUAL, Map.of("terminal", "H1")
        ));
        assertThat(note.processingStatus()).isEqualTo(ShiftNoteProcessingStatus.PENDING);

        InventoryItemResponse inventory = inventoryService.createInventoryItem(new CreateInventoryItemRequest(
            plant.id(), "STL-01", "Alloy Steel", "KG",
            new BigDecimal("200.000"), new BigDecimal("20.000"), new BigDecimal("50.000"), "Supplier A", null
        ));

        ProductionOrderResponse order = productionOrderService.createOrder(new CreateProductionOrderRequest(
            plant.id(), line.id(), "ORD-OPS-1", "GEAR-50", "Drive Gear", 100, (short) 1,
            Instant.now().plusSeconds(14400), new BigDecimal("25000.00"), "USD"
        ));
        ProductionOrderMaterialResponse mat = productionOrderService.addOrderMaterial(
            order.id(),
            new AllocateOrderMaterialRequest(inventory.id(), new BigDecimal("80.000"), new BigDecimal("50.000"))
        );
        assertThat(mat.allocatedQuantity()).isEqualByComparingTo("50.000");

        QualityInspectionResponse inspection = qualityInspectionService.createInspection(
            new CreateQualityInspectionRequest(
                order.id(), line.id(), machine.id(), Instant.now().minusSeconds(30),
                "Shaft Diameter", new BigDecimal("12.0400"), "mm",
                new BigDecimal("11.9800"), new BigDecimal("12.0200"),
                25, 3, InspectionResult.FAIL, "Out of upper spec limit"
            )
        );
        assertThat(inspection.inspectionResult()).isEqualTo(InspectionResult.FAIL);
    }
}
