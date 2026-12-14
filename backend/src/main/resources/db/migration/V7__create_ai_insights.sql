-- =====================================================
-- V7: AI Shift Note Extractions & Incident Playbooks
-- =====================================================

CREATE TABLE shift_note_extractions (
    id UUID PRIMARY KEY,
    shift_note_id UUID NOT NULL UNIQUE REFERENCES shift_notes(id) ON DELETE CASCADE,
    extracted_asset VARCHAR(200) NOT NULL,
    extracted_symptom TEXT NOT NULL,
    extracted_severity VARCHAR(20) NOT NULL,
    raw_response JSONB NOT NULL DEFAULT '{}'::jsonb,
    extracted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE incident_ai_playbooks (
    id UUID PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    incident_summary TEXT NOT NULL,
    root_cause_hypotheses JSONB NOT NULL DEFAULT '[]'::jsonb,
    what_if_scenarios JSONB NOT NULL DEFAULT '[]'::jsonb,
    mitigation_actions JSONB NOT NULL DEFAULT '[]'::jsonb,
    expected_impact TEXT NOT NULL,
    advisory_only BOOLEAN NOT NULL DEFAULT TRUE,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_incident_ai_playbooks_incident ON incident_ai_playbooks(incident_id, generated_at DESC);
