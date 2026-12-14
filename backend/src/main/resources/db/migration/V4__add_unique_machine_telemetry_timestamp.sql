-- ==========================================
-- V4: Unique constraint on (machine_id, recorded_at)
-- ==========================================

ALTER TABLE machine_telemetry
    ADD CONSTRAINT uq_machine_telemetry_machine_recorded
    UNIQUE (machine_id, recorded_at);
