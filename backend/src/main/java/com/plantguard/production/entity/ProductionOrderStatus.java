package com.plantguard.production.entity;

/**
 * Lifecycle status of a production order matching the V3 database check constraint.
 */
public enum ProductionOrderStatus {
    PLANNED,
    RELEASED,
    IN_PROGRESS,
    ON_HOLD,
    COMPLETED,
    CANCELLED
}
