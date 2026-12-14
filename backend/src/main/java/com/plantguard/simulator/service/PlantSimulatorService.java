package com.plantguard.simulator.service;

import com.plantguard.common.exception.InvalidRequestException;
import com.plantguard.common.exception.ResourceNotFoundException;
import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.machine.repository.MachineRepository;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.inventory.repository.InventoryItemRepository;
import com.plantguard.operations.quality.dto.CreateQualityInspectionRequest;
import com.plantguard.operations.quality.entity.InspectionResult;
import com.plantguard.operations.quality.service.QualityInspectionService;
import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.operations.shift.repository.ShiftRepository;
import com.plantguard.plant.entity.Plant;
import com.plantguard.plant.repository.PlantRepository;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.production.repository.ProductionLineRepository;
import com.plantguard.production.repository.ProductionOrderRepository;
import com.plantguard.simulator.SimulationScenario;
import com.plantguard.simulator.SimulatorProperties;
import com.plantguard.simulator.dto.SimulationResultResponse;
import com.plantguard.simulator.dto.SimulationRunRequest;
import com.plantguard.simulator.dto.SimulatorStatusResponse;
import com.plantguard.telemetry.dto.TelemetryIngestionRequest;
import com.plantguard.telemetry.dto.TelemetryResponse;
import com.plantguard.telemetry.entity.TelemetrySourceType;
import com.plantguard.telemetry.repository.MachineTelemetryRepository;
import com.plantguard.telemetry.service.TelemetryService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Controlled deterministic simulator generating synthetic telemetry and operational disruption events.
 *
 * <p>Simulated operating baseline assumptions (demonstration values only):
 * nominal CNC/assembly machine temperature 60-68 C, vibration 1.4-2.4 mm/s, pressure 6.0-6.6 bar,
 * motor current 13.5-15.5 A, spindle speed 3400-3700 RPM, power 9.2-10.8 kW.</p>
 */
@Service
@Transactional(readOnly = true)
public class PlantSimulatorService {

    private final SimulatorProperties properties;
    private final PlantRepository plantRepository;
    private final ProductionLineRepository productionLineRepository;
    private final MachineRepository machineRepository;
    private final MachineTelemetryRepository machineTelemetryRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final ProductionOrderRepository productionOrderRepository;
    private final ShiftRepository shiftRepository;
    private final TelemetryService telemetryService;
    private final QualityInspectionService qualityInspectionService;

    public PlantSimulatorService(
        SimulatorProperties properties,
        PlantRepository plantRepository,
        ProductionLineRepository productionLineRepository,
        MachineRepository machineRepository,
        MachineTelemetryRepository machineTelemetryRepository,
        InventoryItemRepository inventoryItemRepository,
        ProductionOrderRepository productionOrderRepository,
        ShiftRepository shiftRepository,
        TelemetryService telemetryService,
        QualityInspectionService qualityInspectionService
    ) {
        this.properties = properties;
        this.plantRepository = plantRepository;
        this.productionLineRepository = productionLineRepository;
        this.machineRepository = machineRepository;
        this.machineTelemetryRepository = machineTelemetryRepository;
        this.inventoryItemRepository = inventoryItemRepository;
        this.productionOrderRepository = productionOrderRepository;
        this.shiftRepository = shiftRepository;
        this.telemetryService = telemetryService;
        this.qualityInspectionService = qualityInspectionService;
    }

    public SimulatorStatusResponse getStatus() {
        return new SimulatorStatusResponse(
            properties.isEnabled(),
            properties.isSchedulerEnabled(),
            properties.getSeed(),
            properties.getStepIntervalMs()
        );
    }

    /**
     * Idempotently creates a multi-plant demonstration topology when simulation is enabled.
     */
    @Transactional
    public SimulationResultResponse bootstrapDemoTopology() {
        ensureEnabled();
        Instant now = Instant.now();

        Plant pune = ensurePlant("SIM-PLT-1", "Pune Precision Plant", "Pune, MH", "Asia/Kolkata");
        Plant chennai = ensurePlant("SIM-PLT-2", "Chennai Assembly Plant", "Chennai, TN", "Asia/Kolkata");

        ProductionLine puneLine1 = ensureLine(pune, "SIM-L1", "Assembly Line 1", 120);
        ProductionLine puneLine2 = ensureLine(pune, "SIM-L2", "CNC Machining Line 2", 100);
        ProductionLine chennaiLine1 = ensureLine(chennai, "SIM-L3", "Powertrain Line 1", 90);

        ensureMachine(puneLine1, "SIM-M101", "Press Unit 101", "HYDRAULIC_PRESS", (short) 3);
        ensureMachine(puneLine2, "SIM-M204", "CNC Spindle 204", "CNC_MILL", (short) 5);
        ensureMachine(chennaiLine1, "SIM-M301", "Torque Station 301", "ASSEMBLY_ROBOT", (short) 4);

        ensureInventory(pune, "SIM-STL-01", "High-Grade Steel Rod", "KG", "500.000", "100.000", "150.000", "Tata Steel");
        ensureInventory(chennai, "SIM-ALU-01", "Aluminum Housing", "PCS", "300.000", "50.000", "80.000", "Hindalco");

        ensureOrder(pune, puneLine2, "SIM-ORD-408", "SHAFT-90", "Precision Drive Shaft", 200, (short) 1, now.plusSeconds(14400), "18500.00");
        ensureOrder(chennai, chennaiLine1, "SIM-ORD-512", "HOUSING-12", "Gearbox Housing", 150, (short) 2, now.plusSeconds(28800), "12400.00");

        ensureActiveShift(pune, "SIM-DAY", now);
        ensureActiveShift(chennai, "SIM-DAY", now);

        return new SimulationResultResponse(
            SimulationScenario.NORMAL,
            now,
            2,
            3,
            0,
            0,
            2,
            List.of(),
            "Demo multi-plant topology bootstrapped"
        );
    }

    @Transactional
    public SimulationResultResponse runSimulationStep(SimulationRunRequest request) {
        ensureEnabled();
        Instant baseTime = request.recordedAt() != null ? request.recordedAt() : Instant.now().minusSeconds(1);
        if (baseTime.isAfter(Instant.now())) {
            throw new InvalidRequestException("Simulation recordedAt cannot be in the future");
        }

        List<Machine> targets = resolveTargetMachines(request);
        if (targets.isEmpty()) {
            throw new ResourceNotFoundException("No machines found for simulation scope");
        }

        long seed = request.seedOverride() != null ? request.seedOverride() : properties.getSeed();
        Random random = new Random(seed);

        List<UUID> telemetryIds = new ArrayList<>();
        Set<UUID> plantIds = new HashSet<>();
        int inspectionsCreated = 0;
        int inventoryAffected = 0;

        for (Machine machine : targets) {
            ProductionLine line = machine.getProductionLine();
            plantIds.add(line.getPlant().getId());
            Instant uniqueTimestamp = nextAvailableTimestamp(machine.getId(), baseTime);

            TelemetryIngestionRequest telemetryRequest = buildTelemetry(
                machine,
                line,
                request.scenario(),
                uniqueTimestamp,
                random
            );
            TelemetryResponse ingested = telemetryService.ingestTelemetry(telemetryRequest);
            telemetryIds.add(ingested.id());

            if (request.scenario() == SimulationScenario.QUALITY_DEVIATION) {
                qualityInspectionService.createInspection(new CreateQualityInspectionRequest(
                    null,
                    line.getId(),
                    machine.getId(),
                    uniqueTimestamp,
                    "Simulated Bore Tolerance",
                    new BigDecimal("10.1800"),
                    "mm",
                    new BigDecimal("9.9500"),
                    new BigDecimal("10.0500"),
                    25,
                    4,
                    InspectionResult.FAIL,
                    "Simulated quality deviation event"
                ));
                inspectionsCreated++;
            } else if (request.scenario() == SimulationScenario.NORMAL) {
                qualityInspectionService.createInspection(new CreateQualityInspectionRequest(
                    null,
                    line.getId(),
                    machine.getId(),
                    uniqueTimestamp,
                    "Simulated Bore Tolerance",
                    new BigDecimal("10.0000"),
                    "mm",
                    new BigDecimal("9.9500"),
                    new BigDecimal("10.0500"),
                    25,
                    0,
                    InspectionResult.PASS,
                    "Simulated normal quality check"
                ));
                inspectionsCreated++;
            }

            if (request.scenario() == SimulationScenario.MACHINE_DOWNTIME) {
                machine.setStatus(MachineStatus.DOWN);
                machineRepository.save(machine);
            } else if (request.scenario() == SimulationScenario.NORMAL && machine.getStatus() == MachineStatus.DOWN) {
                machine.setStatus(MachineStatus.RUNNING);
                machineRepository.save(machine);
            }

            if (request.scenario() == SimulationScenario.PRODUCTION_SLOWDOWN) {
                line.setStatus(ProductionLineStatus.AT_RISK);
                productionLineRepository.save(line);
            } else if (request.scenario() == SimulationScenario.NORMAL && line.getStatus() != ProductionLineStatus.RUNNING) {
                line.setStatus(ProductionLineStatus.RUNNING);
                productionLineRepository.save(line);
            }
        }

        if (request.scenario() == SimulationScenario.MATERIAL_SHORTAGE) {
            for (UUID plantId : plantIds) {
                List<InventoryItem> items = inventoryItemRepository.findByPlantIdOrderByMaterialCodeAsc(plantId);
                if (!items.isEmpty()) {
                    InventoryItem item = items.get(0);
                    BigDecimal minimumValid = item.getReservedQuantity();
                    BigDecimal shortageTarget = item.getReorderLevel().multiply(new BigDecimal("0.40"))
                        .setScale(3, RoundingMode.HALF_UP);
                    item.setOnHandQuantity(shortageTarget.max(minimumValid));
                    item.setExpectedRestockAt(Instant.now().plusSeconds(43200));
                    inventoryItemRepository.save(item);
                    inventoryAffected++;
                }
            }
        }

        return new SimulationResultResponse(
            request.scenario(),
            Instant.now(),
            plantIds.size(),
            targets.size(),
            telemetryIds.size(),
            inspectionsCreated,
            inventoryAffected,
            telemetryIds,
            "Executed " + request.scenario() + " simulation across " + targets.size() + " machine(s)"
        );
    }

    private TelemetryIngestionRequest buildTelemetry(
        Machine machine,
        ProductionLine line,
        SimulationScenario scenario,
        Instant recordedAt,
        Random random
    ) {
        int targetOutput = Math.max(line.getTargetOutputPerHour(), 60);
        BigDecimal temp;
        BigDecimal vibration;
        BigDecimal pressure = scaled(6.0 + random.nextDouble() * 0.6, 2);
        BigDecimal current;
        int rpm;
        BigDecimal power;
        int output;

        switch (scenario) {
            case ABNORMAL_TELEMETRY -> {
                temp = scaled(88.0 + random.nextDouble() * 10.0, 2);
                vibration = scaled(6.2 + random.nextDouble() * 2.2, 3);
                current = scaled(21.0 + random.nextDouble() * 4.0, 2);
                rpm = 3100 + random.nextInt(250);
                power = scaled(14.5 + random.nextDouble() * 2.5, 2);
                output = (int) Math.round(targetOutput * 0.70);
            }
            case MACHINE_DOWNTIME -> {
                temp = scaled(42.0 + random.nextDouble() * 4.0, 2);
                vibration = scaled(0.050, 3);
                pressure = scaled(0.50, 2);
                current = scaled(0.40, 2);
                rpm = 0;
                power = scaled(0.30, 2);
                output = 0;
            }
            case PRODUCTION_SLOWDOWN -> {
                temp = scaled(70.0 + random.nextDouble() * 5.0, 2);
                vibration = scaled(2.8 + random.nextDouble() * 0.7, 3);
                current = scaled(15.0 + random.nextDouble() * 1.5, 2);
                rpm = 2400 + random.nextInt(300);
                power = scaled(8.0 + random.nextDouble() * 1.0, 2);
                output = (int) Math.round(targetOutput * 0.58);
            }
            default -> {
                temp = scaled(60.0 + random.nextDouble() * 8.0, 2);
                vibration = scaled(1.4 + random.nextDouble() * 1.0, 3);
                current = scaled(13.5 + random.nextDouble() * 2.0, 2);
                rpm = 3400 + random.nextInt(300);
                power = scaled(9.2 + random.nextDouble() * 1.6, 2);
                output = (int) Math.round(targetOutput * (0.95 + random.nextDouble() * 0.07));
            }
        }

        return new TelemetryIngestionRequest(
            machine.getId(),
            recordedAt,
            temp,
            vibration,
            pressure,
            current,
            rpm,
            power,
            output,
            TelemetrySourceType.SIMULATOR,
            Map.of("scenario", scenario.name(), "simulated", true)
        );
    }

    private List<Machine> resolveTargetMachines(SimulationRunRequest request) {
        if (request.machineId() != null) {
            Machine machine = machineRepository.findById(request.machineId())
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found with id: " + request.machineId()));
            return List.of(machine);
        }
        if (request.plantId() != null) {
            if (!plantRepository.existsById(request.plantId())) {
                throw new ResourceNotFoundException("Plant not found with id: " + request.plantId());
            }
            List<ProductionLine> lines = productionLineRepository.findByPlantId(request.plantId());
            List<Machine> machines = new ArrayList<>();
            for (ProductionLine line : lines) {
                machines.addAll(machineRepository.findByProductionLineId(line.getId()));
            }
            return machines;
        }
        return machineRepository.findAll();
    }

    private Instant nextAvailableTimestamp(UUID machineId, Instant desired) {
        Instant candidate = desired;
        while (machineTelemetryRepository.existsByMachineIdAndRecordedAt(machineId, candidate)) {
            candidate = candidate.minusMillis(1);
        }
        return candidate;
    }

    private BigDecimal scaled(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }

    private void ensureEnabled() {
        if (!properties.isEnabled()) {
            throw new InvalidRequestException(
                "Plant simulator is disabled. Set plantguard.simulator.enabled=true to execute simulation."
            );
        }
    }

    private Plant ensurePlant(String code, String name, String location, String timezone) {
        return plantRepository.findByCode(code)
            .orElseGet(() -> plantRepository.save(new Plant(code, name, location, timezone)));
    }

    private ProductionLine ensureLine(Plant plant, String code, String name, int targetOutput) {
        return productionLineRepository.findByPlantIdAndCode(plant.getId(), code)
            .orElseGet(() -> productionLineRepository.save(
                new ProductionLine(plant, code, name, ProductionLineStatus.RUNNING, targetOutput)
            ));
    }

    private Machine ensureMachine(ProductionLine line, String code, String name, String type, short criticality) {
        return machineRepository.findByProductionLineIdAndCode(line.getId(), code)
            .orElseGet(() -> machineRepository.save(
                new Machine(line, code, name, type, MachineStatus.RUNNING, criticality)
            ));
    }

    private void ensureInventory(
        Plant plant,
        String code,
        String name,
        String uom,
        String onHand,
        String reserved,
        String reorder,
        String supplier
    ) {
        if (!inventoryItemRepository.existsByPlantIdAndMaterialCode(plant.getId(), code)) {
            inventoryItemRepository.save(new InventoryItem(
                plant,
                code,
                name,
                uom,
                new BigDecimal(onHand),
                new BigDecimal(reserved),
                new BigDecimal(reorder),
                supplier,
                null
            ));
        }
    }

    private void ensureOrder(
        Plant plant,
        ProductionLine line,
        String orderNumber,
        String productCode,
        String productName,
        int plannedQty,
        short priority,
        Instant dueAt,
        String value
    ) {
        if (!productionOrderRepository.existsByPlantIdAndOrderNumber(plant.getId(), orderNumber)) {
            ProductionOrder order = new ProductionOrder(
                plant,
                line,
                orderNumber,
                productCode,
                productName,
                plannedQty,
                priority,
                dueAt,
                new BigDecimal(value),
                "USD"
            );
            order.setStatus(ProductionOrderStatus.IN_PROGRESS);
            order.setStartedAt(Instant.now().minusSeconds(3600));
            productionOrderRepository.save(order);
        }
    }

    private void ensureActiveShift(Plant plant, String shiftCode, Instant now) {
        if (shiftRepository.findByPlantIdAndStatusOrderByStartsAtDesc(plant.getId(), ShiftStatus.ACTIVE).isEmpty()) {
            Instant start = now.minusSeconds(3600);
            if (!shiftRepository.existsByPlantIdAndShiftCodeAndStartsAt(plant.getId(), shiftCode, start)) {
                shiftRepository.save(new Shift(
                    plant, shiftCode, start, start.plusSeconds(28800), "Shift Lead", 10, 9, ShiftStatus.ACTIVE
                ));
            }
        }
    }
}
