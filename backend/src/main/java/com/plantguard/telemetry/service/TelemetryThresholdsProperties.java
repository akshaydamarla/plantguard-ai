package com.plantguard.telemetry.service;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurable plausibility thresholds for telemetry quality classification.
 *
 * <p>These defaults are demonstration ingestion bounds (not validated industrial standards)
 * used to distinguish plausible readings ({@code VALID}) from extreme sensor spikes ({@code SUSPECT}).</p>
 */
@ConfigurationProperties(prefix = "plantguard.telemetry.thresholds")
public class TelemetryThresholdsProperties {

    private BigDecimal maxPlausibleTemperatureC = new BigDecimal("250.00");
    private BigDecimal maxPlausibleVibrationMmS = new BigDecimal("50.000");
    private BigDecimal maxPlausiblePressureBar = new BigDecimal("100.00");
    private Integer maxPlausibleSpindleRpm = 25000;

    public BigDecimal getMaxPlausibleTemperatureC() {
        return maxPlausibleTemperatureC;
    }

    public void setMaxPlausibleTemperatureC(BigDecimal maxPlausibleTemperatureC) {
        this.maxPlausibleTemperatureC = maxPlausibleTemperatureC;
    }

    public BigDecimal getMaxPlausibleVibrationMmS() {
        return maxPlausibleVibrationMmS;
    }

    public void setMaxPlausibleVibrationMmS(BigDecimal maxPlausibleVibrationMmS) {
        this.maxPlausibleVibrationMmS = maxPlausibleVibrationMmS;
    }

    public BigDecimal getMaxPlausiblePressureBar() {
        return maxPlausiblePressureBar;
    }

    public void setMaxPlausiblePressureBar(BigDecimal maxPlausiblePressureBar) {
        this.maxPlausiblePressureBar = maxPlausiblePressureBar;
    }

    public Integer getMaxPlausibleSpindleRpm() {
        return maxPlausibleSpindleRpm;
    }

    public void setMaxPlausibleSpindleRpm(Integer maxPlausibleSpindleRpm) {
        this.maxPlausibleSpindleRpm = maxPlausibleSpindleRpm;
    }
}
