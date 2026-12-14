package com.plantguard.risk.service;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurable rule-based thresholds and point weights for the deterministic risk engine.
 *
 * <p>Default values are demonstration assumptions for PlantGuard AI and not validated
 * plant-specific industrial standards. Override via environment/properties per plant deployment.</p>
 */
@ConfigurationProperties(prefix = "plantguard.risk")
public class RiskEngineProperties {

    private BigDecimal warningTemperatureC = new BigDecimal("80.00");
    private BigDecimal criticalTemperatureC = new BigDecimal("92.00");
    private BigDecimal warningVibrationMmS = new BigDecimal("4.500");
    private BigDecimal criticalVibrationMmS = new BigDecimal("6.500");
    private double outputSlowdownRatioThreshold = 0.75;
    private long orderSoonWindowSeconds = 14400L;

    public BigDecimal getWarningTemperatureC() {
        return warningTemperatureC;
    }

    public void setWarningTemperatureC(BigDecimal warningTemperatureC) {
        this.warningTemperatureC = warningTemperatureC;
    }

    public BigDecimal getCriticalTemperatureC() {
        return criticalTemperatureC;
    }

    public void setCriticalTemperatureC(BigDecimal criticalTemperatureC) {
        this.criticalTemperatureC = criticalTemperatureC;
    }

    public BigDecimal getWarningVibrationMmS() {
        return warningVibrationMmS;
    }

    public void setWarningVibrationMmS(BigDecimal warningVibrationMmS) {
        this.warningVibrationMmS = warningVibrationMmS;
    }

    public BigDecimal getCriticalVibrationMmS() {
        return criticalVibrationMmS;
    }

    public void setCriticalVibrationMmS(BigDecimal criticalVibrationMmS) {
        this.criticalVibrationMmS = criticalVibrationMmS;
    }

    public double getOutputSlowdownRatioThreshold() {
        return outputSlowdownRatioThreshold;
    }

    public void setOutputSlowdownRatioThreshold(double outputSlowdownRatioThreshold) {
        this.outputSlowdownRatioThreshold = outputSlowdownRatioThreshold;
    }

    public long getOrderSoonWindowSeconds() {
        return orderSoonWindowSeconds;
    }

    public void setOrderSoonWindowSeconds(long orderSoonWindowSeconds) {
        this.orderSoonWindowSeconds = orderSoonWindowSeconds;
    }
}
