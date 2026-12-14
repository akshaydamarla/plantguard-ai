package com.plantguard.operations.shift.dto;

import com.plantguard.operations.shift.entity.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Request payload for assigning an operator to a production line during a shift.
 */
public record CreateShiftAssignmentRequest(
    @NotNull(message = "productionLineId is required")
    UUID productionLineId,

    @NotBlank(message = "operatorCode is required")
    @Size(max = 80, message = "operatorCode must not exceed 80 characters")
    String operatorCode,

    @NotBlank(message = "operatorRole is required")
    @Size(max = 100, message = "operatorRole must not exceed 100 characters")
    String operatorRole,

    @Size(max = 80, message = "skillCode must not exceed 80 characters")
    String skillCode,

    AttendanceStatus attendanceStatus
) {
}
