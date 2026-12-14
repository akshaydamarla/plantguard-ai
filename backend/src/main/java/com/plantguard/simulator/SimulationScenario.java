package com.plantguard.simulator;

/**
 * Operational disruption or baseline scenarios supported by the plant simulator.
 */
public enum SimulationScenario {
    NORMAL,
    ABNORMAL_TELEMETRY,
    MACHINE_DOWNTIME,
    QUALITY_DEVIATION,
    PRODUCTION_SLOWDOWN,
    MATERIAL_SHORTAGE
}
