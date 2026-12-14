package com.plantguard.simulator.dto;

/**
 * Current configuration state of the plant simulator.
 */
public record SimulatorStatusResponse(
    boolean enabled,
    boolean schedulerEnabled,
    long defaultSeed,
    long stepIntervalMs
) {
}
