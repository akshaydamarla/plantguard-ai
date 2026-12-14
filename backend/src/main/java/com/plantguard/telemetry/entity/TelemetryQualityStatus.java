package com.plantguard.telemetry.entity;

/**
 * Data quality classification of a telemetry reading matching the V2 database check constraint.
 */
public enum TelemetryQualityStatus {
    VALID,
    SUSPECT,
    INVALID
}
