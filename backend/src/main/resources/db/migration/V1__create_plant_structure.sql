-- ==========================================
-- V1: Plant Structure
-- ==========================================

-- 1. Plants
CREATE TABLE plants (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(255),
    timezone VARCHAR(60) NOT NULL DEFAULT 'UTC',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Production Lines
CREATE TABLE production_lines (
    id UUID PRIMARY KEY,
    plant_id UUID NOT NULL,

    code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'IDLE',
    target_output_per_hour INTEGER NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_production_lines_plant
        FOREIGN KEY (plant_id)
        REFERENCES plants(id),

    CONSTRAINT uq_production_line_code
        UNIQUE (plant_id, code),

    CONSTRAINT chk_production_line_status
        CHECK (status IN ('RUNNING', 'IDLE', 'AT_RISK', 'DOWN')),

    CONSTRAINT chk_target_output
        CHECK (target_output_per_hour >= 0)
);

-- 3. Machines
CREATE TABLE machines (
    id UUID PRIMARY KEY,
    production_line_id UUID NOT NULL,

    code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    machine_type VARCHAR(100),

    status VARCHAR(30) NOT NULL DEFAULT 'IDLE',
    criticality_level SMALLINT NOT NULL DEFAULT 3,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_machines_production_line
        FOREIGN KEY (production_line_id)
        REFERENCES production_lines(id),

    CONSTRAINT uq_machine_code
        UNIQUE (production_line_id, code),

    CONSTRAINT chk_machine_status
        CHECK (status IN ('RUNNING', 'IDLE', 'MAINTENANCE', 'DOWN')),

    CONSTRAINT chk_machine_criticality
        CHECK (criticality_level BETWEEN 1 AND 5)
);

-- Indexes for frequently accessed relationships
CREATE INDEX idx_production_lines_plant
    ON production_lines(plant_id);

CREATE INDEX idx_machines_production_line
    ON machines(production_line_id);