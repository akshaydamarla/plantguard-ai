package com.plantguard.production.entity;

/**
 * Operational status of a production line matching the V1 database check constraint.
 */
public enum ProductionLineStatus {
    RUNNING,
    IDLE,
    AT_RISK,
    DOWN
}
