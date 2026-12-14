package com.plantguard.operations.shift.dto;

import com.plantguard.operations.shift.entity.Shift;
import com.plantguard.operations.shift.entity.ShiftStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * API representation of a {@link Shift}.
 */
public record ShiftResponse(
    UUID id,
    UUID plantId,
    String plantCode,
    String shiftCode,
    Instant startsAt,
    Instant endsAt,
    String supervisorName,
    Integer plannedOperatorCount,
    Integer actualOperatorCount,
    ShiftStatus status,
    Instant createdAt
) {

    public static ShiftResponse from(Shift shift) {
        return new ShiftResponse(
            shift.getId(),
            shift.getPlant().getId(),
            shift.getPlant().getCode(),
            shift.getShiftCode(),
            shift.getStartsAt(),
            shift.getEndsAt(),
            shift.getSupervisorName(),
            shift.getPlannedOperatorCount(),
            shift.getActualOperatorCount(),
            shift.getStatus(),
            shift.getCreatedAt()
        );
    }
}
