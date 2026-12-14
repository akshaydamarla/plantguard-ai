package com.plantguard.risk.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.quality.entity.InspectionResult;
import com.plantguard.operations.quality.entity.QualityInspection;
import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.operations.shift.entity.ShiftStatus;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.entity.RiskType;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class RiskScoringEngineTest {

    private final RiskScoringEngine engine = new RiskScoringEngine(new RiskEngineProperties());

    @Test
    void returnsLowScoreAndExplanationWhenAllInputsHealthy() {
        Instant now = Instant.now();
        Plant plant = new Plant("PLT-1", "Plant", "Pune", "UTC");
        ProductionLine line = new ProductionLine(plant, "LINE-1", "Line 1", ProductionLineStatus.RUNNING, 100);
        Machine machine = new Machine(line, "M-1", "CNC 1", "CNC", MachineStatus.RUNNING, (short) 3);

        MachineTelemetry telemetry = new MachineTelemetry(machine, now.minusSeconds(10));
        telemetry.setTemperatureC(new BigDecimal("65.00"));
        telemetry.setVibrationMmS(new BigDecimal("1.900"));
        telemetry.setOutputUnitsPerHour(98);
        telemetry.setQualityStatus(TelemetryQualityStatus.VALID);

        RiskScoringEngine.RiskCalculationResult result = engine.calculate(new RiskScoringEngine.RiskEvaluationInput(
            now, MachineStatus.RUNNING, ProductionLineStatus.RUNNING, 100,
            telemetry, List.of(), List.of(), null, null, 0
        ));

        assertThat(result.riskScore()).isEqualTo((short) 0);
        assertThat(result.severity()).isEqualTo(RiskSeverity.LOW);
        assertThat(result.factors()).isEmpty();
        assertThat(result.explanation()).contains("No risk indicators detected");
    }

    @Test
    void computesCriticalExplainableScoreAcrossMultipleDisruptionSources() {
        Instant now = Instant.now();
        Plant plant = new Plant("PLT-1", "Plant", "Pune", "UTC");
        ProductionLine line = new ProductionLine(plant, "LINE-2", "CNC Line 2", ProductionLineStatus.AT_RISK, 100);
        Machine machine = new Machine(line, "M-204", "CNC 204", "CNC", MachineStatus.RUNNING, (short) 5);

        MachineTelemetry telemetry = new MachineTelemetry(machine, now.minusSeconds(5));
        telemetry.setTemperatureC(new BigDecimal("95.00"));
        telemetry.setVibrationMmS(new BigDecimal("7.200"));
        telemetry.setOutputUnitsPerHour(60);
        telemetry.setQualityStatus(TelemetryQualityStatus.SUSPECT);

        ProductionOrder delayedOrder = new ProductionOrder(
            plant, line, "ORD-408", "SHAFT-1", "Shaft", 100, (short) 1,
            now.minusSeconds(300), new BigDecimal("18500.00"), "USD"
        );
        delayedOrder.setStatus(ProductionOrderStatus.IN_PROGRESS);

        InventoryItem lowStock = new InventoryItem(
            plant, "STL-01", "Steel", "KG",
            new BigDecimal("10.000"), new BigDecimal("10.000"), new BigDecimal("50.000"), "Supplier", null
        );

        QualityInspection failedQc = new QualityInspection(
            delayedOrder, line, machine, now.minusSeconds(20), "Diameter",
            new BigDecimal("10.2500"), "mm", new BigDecimal("9.9500"), new BigDecimal("10.0500"),
            25, 5, InspectionResult.FAIL, "Drift"
        );

        Shift shift = new Shift(plant, "DAY", now.minusSeconds(3600), now.plusSeconds(25200), "Lead", 10, 8, ShiftStatus.ACTIVE);

        RiskScoringEngine.RiskCalculationResult result = engine.calculate(new RiskScoringEngine.RiskEvaluationInput(
            now, MachineStatus.RUNNING, ProductionLineStatus.AT_RISK, 100,
            telemetry, List.of(delayedOrder), List.of(lowStock), failedQc, shift, 2
        ));

        assertThat(result.riskScore()).isEqualTo((short) 100);
        assertThat(result.severity()).isEqualTo(RiskSeverity.CRITICAL);
        assertThat(result.primaryRiskType()).isEqualTo(RiskType.MACHINE_DRIFT);
        assertThat(result.revenueAtRisk()).isEqualByComparingTo("18500.00");
        assertThat(result.factors()).hasSizeGreaterThanOrEqualTo(6);
        assertThat(result.explanation()).contains("Temperature exceeded critical");
        assertThat(result.explanation()).contains("ORD-408");
    }
}
