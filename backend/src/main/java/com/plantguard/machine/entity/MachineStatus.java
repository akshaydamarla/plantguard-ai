package com.plantguard.machine.entity;

/**
 * Operational status of a machine matching the V1 database check constraint.
 */
public enum MachineStatus {
    RUNNING,
    IDLE,
    MAINTENANCE,
    DOWN
}
