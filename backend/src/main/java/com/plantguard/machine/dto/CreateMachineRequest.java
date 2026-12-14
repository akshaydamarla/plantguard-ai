package com.plantguard.machine.dto;

import com.plantguard.machine.entity.MachineStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Request payload for registering a machine on a production line.
 */
public record CreateMachineRequest(
    @NotNull(message = "Production line ID is required")
    UUID productionLineId,

    @NotBlank(message = "Machine code is required")
    @Size(max = 50, message = "Machine code must not exceed 50 characters")
    String code,

    @NotBlank(message = "Machine name is required")
    @Size(max = 150, message = "Machine name must not exceed 150 characters")
    String name,

    @Size(max = 100, message = "Machine type must not exceed 100 characters")
    String machineType,

    MachineStatus status,

    @Min(value = 1, message = "Criticality level must be between 1 and 5")
    @Max(value = 5, message = "Criticality level must be between 1 and 5")
    Short criticalityLevel
) {
}
