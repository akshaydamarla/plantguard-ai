package com.plantguard.operations.shift.entity;

/**
 * Lifecycle status of a plant shift matching the V3 database check constraint.
 */
public enum ShiftStatus {
    SCHEDULED,
    ACTIVE,
    COMPLETED,
    CANCELLED
}
