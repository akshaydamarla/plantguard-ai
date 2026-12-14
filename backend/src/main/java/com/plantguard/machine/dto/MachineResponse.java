package com.plantguard.machine.dto;

import com.plantguard.machine.entity.Machine;
import com.plantguard.machine.entity.MachineStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Public API representation of a {@link Machine}.
 */
public record MachineResponse(
    UUID id,
    UUID productionLineId,
    String productionLineCode,
    String code,
    String name,
    String machineType,
    MachineStatus status,
    Short criticalityLevel,
    Instant createdAt,
    Instant updatedAt
) {

    public static MachineResponse from(Machine machine) {
        return new MachineResponse(
            machine.getId(),
            machine.getProductionLine().getId(),
            machine.getProductionLine().getCode(),
            machine.getCode(),
            machine.getName(),
            machine.getMachineType(),
            machine.getStatus(),
            machine.getCriticalityLevel(),
            machine.getCreatedAt(),
            machine.getUpdatedAt()
        );
    }
}
