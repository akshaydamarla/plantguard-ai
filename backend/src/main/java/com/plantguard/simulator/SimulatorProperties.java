package com.plantguard.simulator;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties controlling the plant simulation subsystem.
 * Simulation is disabled by default so production and test environments never generate synthetic data unprompted.
 */
@ConfigurationProperties(prefix = "plantguard.simulator")
public class SimulatorProperties {

    private boolean enabled = false;
    private boolean schedulerEnabled = false;
    private long seed = 42L;
    private long stepIntervalMs = 10000L;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isSchedulerEnabled() {
        return schedulerEnabled;
    }

    public void setSchedulerEnabled(boolean schedulerEnabled) {
        this.schedulerEnabled = schedulerEnabled;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public long getStepIntervalMs() {
        return stepIntervalMs;
    }

    public void setStepIntervalMs(long stepIntervalMs) {
        this.stepIntervalMs = stepIntervalMs;
    }
}
