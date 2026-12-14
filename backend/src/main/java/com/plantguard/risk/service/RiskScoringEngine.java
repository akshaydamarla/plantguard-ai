package com.plantguard.risk.service;

import com.plantguard.machine.entity.MachineStatus;
import com.plantguard.operations.inventory.entity.InventoryItem;
import com.plantguard.operations.quality.entity.InspectionResult;
import com.plantguard.operations.quality.entity.QualityInspection;
import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.production.entity.ProductionLineStatus;
import com.plantguard.production.entity.ProductionOrder;
import com.plantguard.production.entity.ProductionOrderStatus;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.entity.RiskType;
import com.plantguard.telemetry.entity.MachineTelemetry;
import com.plantguard.telemetry.entity.TelemetryQualityStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Pure deterministic, rule-based risk calculation engine.
 * Separated from JPA persistence and HTTP controllers for repeatable testing and auditability.
 */
@Component
public class RiskScoringEngine {

    private final RiskEngineProperties properties;

    public RiskScoringEngine(RiskEngineProperties properties) {
        this.properties = properties;
    }

    public RiskCalculationResult calculate(RiskEvaluationInput input) {
        List<FactorScore> factors = new ArrayList<>();
        Map<RiskType, Integer> categoryTotals = new EnumMap<>(RiskType.class);
        for (RiskType type : RiskType.values()) {
            categoryTotals.put(type, 0);
        }

        evaluateMachineStatus(input, factors, categoryTotals);
        evaluateTelemetry(input, factors, categoryTotals);
        evaluateOrders(input, factors, categoryTotals);
        evaluateInventory(input, factors, categoryTotals);
        evaluateQuality(input, factors, categoryTotals);
        evaluateShiftWorkforce(input, factors, categoryTotals);

        int rawScore = factors.stream().mapToInt(FactorScore::points).sum();
        short finalScore = (short) Math.min(100, Math.max(0, rawScore));
        RiskSeverity severity = classifySeverity(finalScore);

        RiskType primaryRiskType = categoryTotals.entrySet().stream()
            .max(Comparator.comparingInt(Map.Entry::getValue))
            .filter(entry -> entry.getValue() > 0)
            .map(Map.Entry::getKey)
            .orElse(RiskType.MACHINE_DRIFT);

        String explanation = factors.isEmpty()
            ? "No risk indicators detected; machine and line operating within normal baseline bounds."
            : factors.stream()
                .map(f -> f.description() + " (+" + f.points() + " pts)")
                .collect(Collectors.joining("; "));

        BigDecimal revenueAtRisk = computeRevenueAtRisk(input.activeOrders(), finalScore);

        return new RiskCalculationResult(
            finalScore,
            severity,
            primaryRiskType,
            revenueAtRisk,
            explanation,
            factors
        );
    }

    private void evaluateMachineStatus(
        RiskEvaluationInput input,
        List<FactorScore> factors,
        Map<RiskType, Integer> totals
    ) {
        if (input.machineStatus() == MachineStatus.DOWN) {
            addFactor(factors, totals, RiskType.MACHINE_DRIFT, "MACHINE_STATUS", 40,
                "Machine is currently DOWN", "DOWN");
        } else if (input.machineStatus() == MachineStatus.MAINTENANCE) {
            addFactor(factors, totals, RiskType.MACHINE_DRIFT, "MACHINE_STATUS", 20,
                "Machine is in MAINTENANCE status", "MAINTENANCE");
        }
        if (input.lineStatus() == ProductionLineStatus.DOWN) {
            addFactor(factors, totals, RiskType.PRODUCTION_DELAY, "LINE_STATUS", 30,
                "Production line is DOWN", "DOWN");
        } else if (input.lineStatus() == ProductionLineStatus.AT_RISK) {
            addFactor(factors, totals, RiskType.PRODUCTION_DELAY, "LINE_STATUS", 15,
                "Production line is flagged AT_RISK", "AT_RISK");
        }
    }

    private void evaluateTelemetry(
        RiskEvaluationInput input,
        List<FactorScore> factors,
        Map<RiskType, Integer> totals
    ) {
        MachineTelemetry reading = input.latestTelemetry();
        if (reading == null) {
            return;
        }

        if (reading.getQualityStatus() == TelemetryQualityStatus.SUSPECT) {
            addFactor(factors, totals, RiskType.MACHINE_DRIFT, "TELEMETRY_QUALITY", 15,
                "Latest telemetry reading marked SUSPECT by plausibility check", "SUSPECT");
        } else if (reading.getQualityStatus() == TelemetryQualityStatus.INVALID) {
            addFactor(factors, totals, RiskType.MACHINE_DRIFT, "TELEMETRY_QUALITY", 20,
                "Latest telemetry reading marked INVALID", "INVALID");
        }

        BigDecimal temp = reading.getTemperatureC();
        if (temp != null) {
            if (temp.compareTo(properties.getCriticalTemperatureC()) >= 0) {
                addFactor(factors, totals, RiskType.MACHINE_DRIFT, "TELEMETRY", 25,
                    "Temperature exceeded critical demonstration threshold", temp + " C");
            } else if (temp.compareTo(properties.getWarningTemperatureC()) >= 0) {
                addFactor(factors, totals, RiskType.MACHINE_DRIFT, "TELEMETRY", 15,
                    "Temperature exceeded warning demonstration threshold", temp + " C");
            }
        }

        BigDecimal vib = reading.getVibrationMmS();
        if (vib != null) {
            if (vib.compareTo(properties.getCriticalVibrationMmS()) >= 0) {
                addFactor(factors, totals, RiskType.MACHINE_DRIFT, "TELEMETRY", 25,
                    "Vibration exceeded critical demonstration threshold", vib + " mm/s");
            } else if (vib.compareTo(properties.getWarningVibrationMmS()) >= 0) {
                addFactor(factors, totals, RiskType.MACHINE_DRIFT, "TELEMETRY", 15,
                    "Vibration exceeded warning demonstration threshold", vib + " mm/s");
            }
        }

        if (reading.getOutputUnitsPerHour() != null && input.targetOutputPerHour() > 0) {
            double ratio = (double) reading.getOutputUnitsPerHour() / input.targetOutputPerHour();
            if (ratio < properties.getOutputSlowdownRatioThreshold()) {
                addFactor(factors, totals, RiskType.PRODUCTION_DELAY, "PRODUCTION_OUTPUT", 15,
                    "Output rate dropped below slowdown threshold",
                    reading.getOutputUnitsPerHour() + "/" + input.targetOutputPerHour() + " units/hr");
            }
        }
    }

    private void evaluateOrders(
        RiskEvaluationInput input,
        List<FactorScore> factors,
        Map<RiskType, Integer> totals
    ) {
        Instant now = input.evaluatedAt();
        Instant soonCutoff = now.plusSeconds(properties.getOrderSoonWindowSeconds());

        for (ProductionOrder order : input.activeOrders()) {
            if (order.getStatus() == ProductionOrderStatus.ON_HOLD) {
                addFactor(factors, totals, RiskType.PRODUCTION_DELAY, "ORDER_DELAY", 20,
                    "Active production order " + order.getOrderNumber() + " is ON_HOLD", order.getOrderNumber());
                break;
            }
            if (order.getDueAt().isBefore(now)) {
                addFactor(factors, totals, RiskType.PRODUCTION_DELAY, "ORDER_DELAY", 25,
                    "Production order " + order.getOrderNumber() + " is past due", order.getOrderNumber());
                break;
            }
            double completion = order.getPlannedQuantity() > 0
                ? (double) order.getCompletedQuantity() / order.getPlannedQuantity()
                : 1.0;
            if (!order.getDueAt().isAfter(soonCutoff) && completion < 0.50) {
                addFactor(factors, totals, RiskType.PRODUCTION_DELAY, "ORDER_DELAY", 15,
                    "Order " + order.getOrderNumber() + " due soon with under 50% completion",
                    Math.round(completion * 100) + "%");
                break;
            }
        }
    }

    private void evaluateInventory(
        RiskEvaluationInput input,
        List<FactorScore> factors,
        Map<RiskType, Integer> totals
    ) {
        for (InventoryItem item : input.inventoryItems()) {
            if (item.getAvailableQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                addFactor(factors, totals, RiskType.MATERIAL_STOCKOUT, "INVENTORY", 25,
                    "Material " + item.getMaterialCode() + " has zero available unreserved stock",
                    item.getAvailableQuantity().toPlainString());
                return;
            }
            if (item.getOnHandQuantity().compareTo(item.getReorderLevel()) <= 0) {
                addFactor(factors, totals, RiskType.MATERIAL_STOCKOUT, "INVENTORY", 15,
                    "Material " + item.getMaterialCode() + " is at or below reorder level",
                    item.getOnHandQuantity() + " <= " + item.getReorderLevel());
                return;
            }
        }
    }

    private void evaluateQuality(
        RiskEvaluationInput input,
        List<FactorScore> factors,
        Map<RiskType, Integer> totals
    ) {
        QualityInspection latest = input.latestInspection();
        if (latest == null) {
            return;
        }
        if (latest.getInspectionResult() == InspectionResult.FAIL) {
            addFactor(factors, totals, RiskType.QUALITY_DEVIATION, "QUALITY", 20,
                "Latest quality inspection FAILED for " + latest.getCharacteristicName(),
                latest.getDefectiveUnits() + "/" + latest.getSampleSize() + " defective");
        } else if (latest.getInspectionResult() == InspectionResult.WARNING) {
            addFactor(factors, totals, RiskType.QUALITY_DEVIATION, "QUALITY", 10,
                "Latest quality inspection raised WARNING for " + latest.getCharacteristicName(),
                latest.getDefectiveUnits() + "/" + latest.getSampleSize() + " defective");
        }
    }

    private void evaluateShiftWorkforce(
        RiskEvaluationInput input,
        List<FactorScore> factors,
        Map<RiskType, Integer> totals
    ) {
        if (input.absentOperatorCount() >= 2) {
            addFactor(factors, totals, RiskType.WORKFORCE_GAP, "WORKFORCE", 15,
                "Multiple operators absent on active shift", input.absentOperatorCount() + " absent");
            return;
        }
        Shift activeShift = input.activeShift();
        if (activeShift != null && activeShift.getActualOperatorCount() < activeShift.getPlannedOperatorCount()) {
            int gap = activeShift.getPlannedOperatorCount() - activeShift.getActualOperatorCount();
            addFactor(factors, totals, RiskType.WORKFORCE_GAP, "WORKFORCE", 10,
                "Active shift staffing below planned operator count", "-" + gap + " operators");
        }
    }

    private void addFactor(
        List<FactorScore> factors,
        Map<RiskType, Integer> totals,
        RiskType riskType,
        String category,
        int points,
        String description,
        String metricValue
    ) {
        factors.add(new FactorScore(category, (short) points, description, metricValue));
        totals.merge(riskType, points, Integer::sum);
    }

    private RiskSeverity classifySeverity(short score) {
        if (score >= 75) {
            return RiskSeverity.CRITICAL;
        }
        if (score >= 50) {
            return RiskSeverity.HIGH;
        }
        if (score >= 25) {
            return RiskSeverity.MEDIUM;
        }
        return RiskSeverity.LOW;
    }

    private BigDecimal computeRevenueAtRisk(List<ProductionOrder> activeOrders, short finalScore) {
        if (finalScore < 25 || activeOrders.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return activeOrders.stream()
            .map(ProductionOrder::getOrderValueAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record RiskEvaluationInput(
        Instant evaluatedAt,
        MachineStatus machineStatus,
        ProductionLineStatus lineStatus,
        int targetOutputPerHour,
        MachineTelemetry latestTelemetry,
        List<ProductionOrder> activeOrders,
        List<InventoryItem> inventoryItems,
        QualityInspection latestInspection,
        Shift activeShift,
        int absentOperatorCount
    ) {
    }

    public record FactorScore(String category, short points, String description, String metricValue) {
    }

    public record RiskCalculationResult(
        short riskScore,
        RiskSeverity severity,
        RiskType primaryRiskType,
        BigDecimal revenueAtRisk,
        String explanation,
        List<FactorScore> factors
    ) {
    }
}
