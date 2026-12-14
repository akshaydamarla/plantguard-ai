package com.plantguard.simulator.dto;

import com.plantguard.simulator.SimulationScenario;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Summary of records generated and updated by a simulation run or bootstrap.
 */
public record SimulationResultResponse(
    SimulationScenario scenario,
    Instant executedAt,
    int plantsAffected,
    int machinesSimulated,
    int telemetryRecordsCreated,
    int qualityInspectionsCreated,
    int inventoryItemsAffected,
    List<UUID> telemetryIds,
    String summary
) {
}
