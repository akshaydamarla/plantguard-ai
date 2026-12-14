-- =====================================================
-- V6: Alerts, Incidents, Mitigations, History & Work Orders
-- =====================================================

CREATE TABLE risk_alerts (
    id UUID PRIMARY KEY,
    plant_id UUID NOT NULL REFERENCES plants(id),
    production_line_id UUID NOT NULL REFERENCES production_lines(id),
    machine_id UUID REFERENCES machines(id),
    risk_assessment_id UUID NOT NULL REFERENCES risk_assessments(id),

    risk_type VARCHAR(40) NOT NULL CHECK (
        risk_type IN ('MACHINE_DRIFT', 'MATERIAL_STOCKOUT', 'QUALITY_DEVIATION', 'WORKFORCE_GAP', 'PRODUCTION_DELAY')
    ),
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'ESCALATED', 'MITIGATED')),
    priority_score NUMERIC(6, 2) NOT NULL DEFAULT 0 CHECK (priority_score >= 0),
    headline VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE incidents (
    id UUID PRIMARY KEY,
    plant_id UUID NOT NULL REFERENCES plants(id),
    production_line_id UUID NOT NULL REFERENCES production_lines(id),
    machine_id UUID REFERENCES machines(id),
    risk_alert_id UUID REFERENCES risk_alerts(id),

    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(20) NOT NULL DEFAULT 'DETECTED' CHECK (status IN ('DETECTED', 'TRIAGED', 'APPROVED', 'RESOLVED')),
    assigned_to VARCHAR(120),
    investigation_notes TEXT,
    approved_by VARCHAR(120),
    approved_at TIMESTAMPTZ,
    resolution_notes TEXT,
    resolved_by VARCHAR(120),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE mitigation_actions (
    id UUID PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    action_title VARCHAR(200) NOT NULL,
    action_description TEXT NOT NULL,
    source VARCHAR(20) NOT NULL DEFAULT 'RULE' CHECK (source IN ('RULE', 'AI_ADVISORY', 'MANUAL')),
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED')),
    decided_by VARCHAR(120),
    decision_notes TEXT,
    decided_at TIMESTAMPTZ,
    executed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE incident_history (
    id UUID PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    from_status VARCHAR(20),
    to_status VARCHAR(20) NOT NULL,
    actor VARCHAR(120) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    notes TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE work_orders (
    id UUID PRIMARY KEY,
    plant_id UUID NOT NULL REFERENCES plants(id),
    production_line_id UUID NOT NULL REFERENCES production_lines(id),
    machine_id UUID REFERENCES machines(id),
    incident_id UUID NOT NULL REFERENCES incidents(id),

    order_code VARCHAR(80) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    instructions TEXT NOT NULL,
    assigned_to VARCHAR(120),
    status VARCHAR(25) NOT NULL DEFAULT 'PENDING_APPROVAL' CHECK (
        status IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'IN_PROGRESS', 'COMPLETED')
    ),
    approved_by VARCHAR(120),
    approved_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    completion_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_risk_alerts_plant_status ON risk_alerts(plant_id, status);
CREATE INDEX idx_incidents_plant_status ON incidents(plant_id, status);
CREATE INDEX idx_incident_history_incident ON incident_history(incident_id, occurred_at ASC);
CREATE INDEX idx_work_orders_incident ON work_orders(incident_id);
CREATE INDEX idx_work_orders_status ON work_orders(status);
