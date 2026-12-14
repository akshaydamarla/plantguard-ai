-- =====================================================
-- V3: Operational Inputs
-- PlantGuard AI
-- =====================================================


-- =====================================================
-- 1. SHIFTS
-- =====================================================

CREATE TABLE shifts (
    id UUID PRIMARY KEY,

    plant_id UUID NOT NULL,

    shift_code VARCHAR(30) NOT NULL,

    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,

    supervisor_name VARCHAR(150),

    planned_operator_count INTEGER NOT NULL DEFAULT 0,
    actual_operator_count INTEGER NOT NULL DEFAULT 0,

    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_shifts_plant
        FOREIGN KEY (plant_id)
        REFERENCES plants(id),

    CONSTRAINT chk_shift_time
        CHECK (ends_at > starts_at),

    CONSTRAINT chk_shift_planned_operators
        CHECK (planned_operator_count >= 0),

    CONSTRAINT chk_shift_actual_operators
        CHECK (actual_operator_count >= 0),

    CONSTRAINT chk_shift_status
        CHECK (status IN (
            'SCHEDULED',
            'ACTIVE',
            'COMPLETED',
            'CANCELLED'
        )),

    CONSTRAINT uq_plant_shift
        UNIQUE (plant_id, shift_code, starts_at)
);


-- =====================================================
-- 2. SHIFT ASSIGNMENTS
-- =====================================================

CREATE TABLE shift_assignments (
    id UUID PRIMARY KEY,

    shift_id UUID NOT NULL,
    production_line_id UUID NOT NULL,

    operator_code VARCHAR(80) NOT NULL,
    operator_role VARCHAR(100) NOT NULL,

    skill_code VARCHAR(80),

    attendance_status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_assignments_shift
        FOREIGN KEY (shift_id)
        REFERENCES shifts(id),

    CONSTRAINT fk_assignments_line
        FOREIGN KEY (production_line_id)
        REFERENCES production_lines(id),

    CONSTRAINT chk_attendance_status
        CHECK (attendance_status IN (
            'SCHEDULED',
            'PRESENT',
            'ABSENT',
            'REASSIGNED'
        )),

    CONSTRAINT uq_shift_operator
        UNIQUE (shift_id, operator_code)
);


-- =====================================================
-- 3. SHIFT NOTES
-- =====================================================

CREATE TABLE shift_notes (
    id UUID PRIMARY KEY,

    shift_id UUID NOT NULL,

    production_line_id UUID,
    machine_id UUID,

    author_reference VARCHAR(120),

    note_text TEXT NOT NULL,

    noted_at TIMESTAMPTZ NOT NULL,

    source_type VARCHAR(20) NOT NULL DEFAULT 'MANUAL',

    processing_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_notes_shift
        FOREIGN KEY (shift_id)
        REFERENCES shifts(id),

    CONSTRAINT fk_notes_line
        FOREIGN KEY (production_line_id)
        REFERENCES production_lines(id),

    CONSTRAINT fk_notes_machine
        FOREIGN KEY (machine_id)
        REFERENCES machines(id),

    CONSTRAINT chk_note_source
        CHECK (source_type IN (
            'MANUAL',
            'SIMULATOR',
            'IMPORT'
        )),

    CONSTRAINT chk_note_processing
        CHECK (processing_status IN (
            'PENDING',
            'PROCESSED',
            'FAILED'
        )),

    CONSTRAINT chk_note_text
        CHECK (LENGTH(TRIM(note_text)) > 0)
);


-- =====================================================
-- 4. PRODUCTION ORDERS
-- =====================================================

CREATE TABLE production_orders (
    id UUID PRIMARY KEY,

    plant_id UUID NOT NULL,
    production_line_id UUID NOT NULL,

    order_number VARCHAR(80) NOT NULL,

    product_code VARCHAR(80) NOT NULL,
    product_name VARCHAR(150),

    planned_quantity INTEGER NOT NULL,
    completed_quantity INTEGER NOT NULL DEFAULT 0,

    priority SMALLINT NOT NULL DEFAULT 3,

    status VARCHAR(25) NOT NULL DEFAULT 'PLANNED',

    due_at TIMESTAMPTZ NOT NULL,

    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,

    order_value_amount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    currency_code CHAR(3) NOT NULL DEFAULT 'INR',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_orders_plant
        FOREIGN KEY (plant_id)
        REFERENCES plants(id),

    CONSTRAINT fk_orders_line
        FOREIGN KEY (production_line_id)
        REFERENCES production_lines(id),

    CONSTRAINT uq_plant_order
        UNIQUE (plant_id, order_number),

    CONSTRAINT chk_order_quantity
        CHECK (
            planned_quantity > 0
            AND completed_quantity >= 0
            AND completed_quantity <= planned_quantity
        ),

    CONSTRAINT chk_order_priority
        CHECK (priority BETWEEN 1 AND 5),

    CONSTRAINT chk_order_value
        CHECK (order_value_amount >= 0),

    CONSTRAINT chk_order_status
        CHECK (status IN (
            'PLANNED',
            'RELEASED',
            'IN_PROGRESS',
            'ON_HOLD',
            'COMPLETED',
            'CANCELLED'
        )),

    CONSTRAINT chk_order_completion
        CHECK (
            completed_at IS NULL
            OR status = 'COMPLETED'
        )
);


-- =====================================================
-- 5. INVENTORY ITEMS
-- =====================================================

CREATE TABLE inventory_items (
    id UUID PRIMARY KEY,

    plant_id UUID NOT NULL,

    material_code VARCHAR(80) NOT NULL,
    material_name VARCHAR(150) NOT NULL,

    unit_of_measure VARCHAR(30) NOT NULL,

    on_hand_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0,

    reserved_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0,

    reorder_level NUMERIC(14, 3) NOT NULL DEFAULT 0,

    supplier_name VARCHAR(150),

    expected_restock_at TIMESTAMPTZ,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_inventory_plant
        FOREIGN KEY (plant_id)
        REFERENCES plants(id),

    CONSTRAINT uq_plant_material
        UNIQUE (plant_id, material_code),

    CONSTRAINT chk_inventory_quantities
        CHECK (
            on_hand_quantity >= 0
            AND reserved_quantity >= 0
            AND reserved_quantity <= on_hand_quantity
            AND reorder_level >= 0
        )
);


-- =====================================================
-- 6. PRODUCTION ORDER MATERIAL REQUIREMENTS
-- =====================================================

CREATE TABLE production_order_materials (
    id UUID PRIMARY KEY,

    production_order_id UUID NOT NULL,
    inventory_item_id UUID NOT NULL,

    required_quantity NUMERIC(14, 3) NOT NULL,

    allocated_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0,

    CONSTRAINT fk_order_material_order
        FOREIGN KEY (production_order_id)
        REFERENCES production_orders(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_order_material_inventory
        FOREIGN KEY (inventory_item_id)
        REFERENCES inventory_items(id),

    CONSTRAINT uq_order_material
        UNIQUE (production_order_id, inventory_item_id),

    CONSTRAINT chk_material_requirement
        CHECK (
            required_quantity > 0
            AND allocated_quantity >= 0
            AND allocated_quantity <= required_quantity
        )
);


-- =====================================================
-- 7. QUALITY INSPECTIONS
-- =====================================================

CREATE TABLE quality_inspections (
    id UUID PRIMARY KEY,

    production_order_id UUID,

    production_line_id UUID NOT NULL,
    machine_id UUID,

    inspected_at TIMESTAMPTZ NOT NULL,

    characteristic_name VARCHAR(150) NOT NULL,

    measured_value NUMERIC(14, 4) NOT NULL,

    unit_of_measure VARCHAR(30),

    lower_spec_limit NUMERIC(14, 4),
    upper_spec_limit NUMERIC(14, 4),

    sample_size INTEGER NOT NULL,

    defective_units INTEGER NOT NULL DEFAULT 0,

    inspection_result VARCHAR(20) NOT NULL,

    notes TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_inspection_order
        FOREIGN KEY (production_order_id)
        REFERENCES production_orders(id),

    CONSTRAINT fk_inspection_line
        FOREIGN KEY (production_line_id)
        REFERENCES production_lines(id),

    CONSTRAINT fk_inspection_machine
        FOREIGN KEY (machine_id)
        REFERENCES machines(id),

    CONSTRAINT chk_quality_sample
        CHECK (
            sample_size > 0
            AND defective_units >= 0
            AND defective_units <= sample_size
        ),

    CONSTRAINT chk_quality_limits
        CHECK (
            lower_spec_limit IS NULL
            OR upper_spec_limit IS NULL
            OR lower_spec_limit <= upper_spec_limit
        ),

    CONSTRAINT chk_inspection_result
        CHECK (inspection_result IN (
            'PASS',
            'WARNING',
            'FAIL'
        ))
);


-- =====================================================
-- INDEXES
-- =====================================================

CREATE INDEX idx_shifts_plant_time
    ON shifts(plant_id, starts_at DESC);

CREATE INDEX idx_shift_assignments_line
    ON shift_assignments(production_line_id);

CREATE INDEX idx_shift_notes_shift
    ON shift_notes(shift_id, noted_at DESC);

CREATE INDEX idx_shift_notes_processing
    ON shift_notes(processing_status);

CREATE INDEX idx_orders_line_status
    ON production_orders(production_line_id, status);

CREATE INDEX idx_orders_due
    ON production_orders(due_at);

CREATE INDEX idx_inventory_plant
    ON inventory_items(plant_id);

CREATE INDEX idx_order_materials_inventory
    ON production_order_materials(inventory_item_id);

CREATE INDEX idx_quality_line_time
    ON quality_inspections(production_line_id, inspected_at DESC);

CREATE INDEX idx_quality_machine_time
    ON quality_inspections(machine_id, inspected_at DESC);