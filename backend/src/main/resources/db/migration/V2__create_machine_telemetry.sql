-- ==========================================
-- V2: Machine Telemetry
-- ==========================================

CREATE TABLE machine_telemetry (

    id UUID PRIMARY KEY,

    machine_id UUID NOT NULL,

    -- Sensor event timestamp
    recorded_at TIMESTAMPTZ NOT NULL,

    -- Backend ingestion timestamp
    ingested_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Machine sensor measurements
    temperature_c NUMERIC(8, 2),
    vibration_mm_s NUMERIC(8, 3),
    pressure_bar NUMERIC(8, 2),
    motor_current_a NUMERIC(8, 2),
    spindle_speed_rpm INTEGER,
    power_kw NUMERIC(8, 2),

    -- Production performance
    output_units_per_hour INTEGER,

    -- Source identification
    source_type VARCHAR(30) NOT NULL DEFAULT 'SIMULATOR',

    -- Data quality
    quality_status VARCHAR(20) NOT NULL DEFAULT 'VALID',

    -- Original sensor payload
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb,

    CONSTRAINT fk_telemetry_machine
        FOREIGN KEY (machine_id)
        REFERENCES machines(id),

    CONSTRAINT chk_telemetry_temperature
        CHECK (temperature_c IS NULL OR temperature_c >= 0),

    CONSTRAINT chk_telemetry_vibration
        CHECK (vibration_mm_s IS NULL OR vibration_mm_s >= 0),

    CONSTRAINT chk_telemetry_pressure
        CHECK (pressure_bar IS NULL OR pressure_bar >= 0),

    CONSTRAINT chk_telemetry_current
        CHECK (motor_current_a IS NULL OR motor_current_a >= 0),

    CONSTRAINT chk_telemetry_speed
        CHECK (spindle_speed_rpm IS NULL OR spindle_speed_rpm >= 0),

    CONSTRAINT chk_telemetry_power
        CHECK (power_kw IS NULL OR power_kw >= 0),

    CONSTRAINT chk_telemetry_output
        CHECK (output_units_per_hour IS NULL OR output_units_per_hour >= 0),

    CONSTRAINT chk_telemetry_source
        CHECK (source_type IN ('SIMULATOR', 'SENSOR', 'IMPORT')),

    CONSTRAINT chk_telemetry_quality
        CHECK (quality_status IN ('VALID', 'SUSPECT', 'INVALID'))
);

-- Optimized for retrieving recent readings
-- for a particular machine.

CREATE INDEX idx_telemetry_machine_recorded
    ON machine_telemetry(machine_id, recorded_at DESC);

-- Optimized for time-based telemetry queries.

CREATE INDEX idx_telemetry_recorded_at
    ON machine_telemetry(recorded_at DESC);