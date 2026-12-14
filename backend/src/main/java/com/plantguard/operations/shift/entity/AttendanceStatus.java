package com.plantguard.operations.shift.entity;

/**
 * Operator attendance status for a shift assignment matching the V3 check constraint.
 */
public enum AttendanceStatus {
    SCHEDULED,
    PRESENT,
    ABSENT,
    REASSIGNED
}
