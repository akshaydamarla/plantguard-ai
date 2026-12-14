package com.plantguard.machine.dto;

import com.plantguard.machine.entity.MachineStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Request payload for updating a machine.
 */
public record UpdateMachineRequest(
    UUID productionLineId,

    @NotBlank(message = "Machine name is required")
    @Size(max = 150, message = "Machine name must not exceed 150 characters")
    String name,

    @Size(max = 100, message = "Machine type must not exceed 100 characters")
    String machineType,

    @NotNull(message = "Machine status is required")
    MachineStatus status,

    @NotNull(message = "Criticality level is required")
    @Min(value = 1, message = "Criticality level must be between 1 and 5")
    @Max(value = 5, message = "Criticality level must be between 1 and 5")
    Short criticalityLevel
) {
}
