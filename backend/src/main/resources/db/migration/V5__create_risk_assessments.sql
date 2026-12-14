-- ==========================================
-- V5: Deterministic Risk Assessments
-- ==========================================

CREATE TABLE risk_assessments (
    id UUID PRIMARY KEY,
    plant_id UUID NOT NULL REFERENCES plants(id),
    production_line_id UUID NOT NULL REFERENCES production_lines(id),
    machine_id UUID REFERENCES machines(id),

    risk_score SMALLINT NOT NULL CHECK (risk_score BETWEEN 0 AND 100),
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    primary_risk_type VARCHAR(40) NOT NULL CHECK (
        primary_risk_type IN (
            'MACHINE_DRIFT',
            'MATERIAL_STOCKOUT',
            'QUALITY_DEVIATION',
            'WORKFORCE_GAP',
            'PRODUCTION_DELAY'
        )
    ),
    revenue_at_risk NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (revenue_at_risk >= 0),
    explanation TEXT NOT NULL,
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE risk_factors (
    id UUID PRIMARY KEY,
    risk_assessment_id UUID NOT NULL REFERENCES risk_assessments(id) ON DELETE CASCADE,
    category VARCHAR(40) NOT NULL,
    points SMALLINT NOT NULL CHECK (points >= 0),
    description TEXT NOT NULL,
    metric_value VARCHAR(120)
);

CREATE INDEX idx_risk_assessments_line_time
    ON risk_assessments(production_line_id, assessed_at DESC);

CREATE INDEX idx_risk_assessments_machine_time
    ON risk_assessments(machine_id, assessed_at DESC);

CREATE INDEX idx_risk_factors_assessment
    ON risk_factors(risk_assessment_id);
