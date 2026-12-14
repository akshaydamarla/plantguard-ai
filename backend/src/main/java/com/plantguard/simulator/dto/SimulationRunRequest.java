package com.plantguard.simulator.dto;

import com.plantguard.simulator.SimulationScenario;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/**
 * Request payload to trigger a controlled deterministic simulation step.
 */
public record SimulationRunRequest(
    UUID plantId,
    UUID machineId,
    @NotNull(message = "scenario is required")
    SimulationScenario scenario,
    Instant recordedAt,
    Long seedOverride
) {
}
