package com.plantguard.operations.shift.dto;

import com.plantguard.operations.shift.entity.AttendanceStatus;
import com.plantguard.operations.shift.entity.ShiftAssignment;
import java.time.Instant;
import java.util.UUID;

/**
 * API representation of a {@link ShiftAssignment}.
 */
public record ShiftAssignmentResponse(
    UUID id,
    UUID shiftId,
    UUID productionLineId,
    String productionLineCode,
    String operatorCode,
    String operatorRole,
    String skillCode,
    AttendanceStatus attendanceStatus,
    Instant createdAt
) {

    public static ShiftAssignmentResponse from(ShiftAssignment assignment) {
        return new ShiftAssignmentResponse(
            assignment.getId(),
            assignment.getShift().getId(),
            assignment.getProductionLine().getId(),
            assignment.getProductionLine().getCode(),
            assignment.getOperatorCode(),
            assignment.getOperatorRole(),
            assignment.getSkillCode(),
            assignment.getAttendanceStatus(),
            assignment.getCreatedAt()
        );
    }
}
