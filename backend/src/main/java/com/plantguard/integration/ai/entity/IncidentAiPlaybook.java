package com.plantguard.integration.ai.entity;

import com.plantguard.incident.entity.Incident;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Persisted AI-generated advisory playbook for an incident.
 * Hypotheses and mitigations are strictly advisory until reviewed and approved by a human manager.
 */
@Entity
@Table(name = "incident_ai_playbooks")
public class IncidentAiPlaybook {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @Column(name = "incident_summary", nullable = false, columnDefinition = "TEXT")
    private String incidentSummary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "root_cause_hypotheses", nullable = false, columnDefinition = "jsonb")
    private List<String> rootCauseHypotheses = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "what_if_scenarios", nullable = false, columnDefinition = "jsonb")
    private List<String> whatIfScenarios = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "mitigation_actions", nullable = false, columnDefinition = "jsonb")
    private List<String> mitigationActions = new ArrayList<>();

    @Column(name = "expected_impact", nullable = false, columnDefinition = "TEXT")
    private String expectedImpact;

    @Column(name = "advisory_only", nullable = false)
    private boolean advisoryOnly = true;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private Instant generatedAt;

    protected IncidentAiPlaybook() {
    }

    public IncidentAiPlaybook(
        Incident incident,
        String incidentSummary,
        List<String> rootCauseHypotheses,
        List<String> whatIfScenarios,
        List<String> mitigationActions,
        String expectedImpact
    ) {
        this.incident = incident;
        this.incidentSummary = incidentSummary;
        if (rootCauseHypotheses != null) {
            this.rootCauseHypotheses = new ArrayList<>(rootCauseHypotheses);
        }
        if (whatIfScenarios != null) {
            this.whatIfScenarios = new ArrayList<>(whatIfScenarios);
        }
        if (mitigationActions != null) {
            this.mitigationActions = new ArrayList<>(mitigationActions);
        }
        this.expectedImpact = expectedImpact;
    }

    @PrePersist
    protected void onCreate() {
        if (this.generatedAt == null) {
            this.generatedAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public String getIncidentSummary() {
        return incidentSummary;
    }

    public List<String> getRootCauseHypotheses() {
        return rootCauseHypotheses;
    }

    public List<String> getWhatIfScenarios() {
        return whatIfScenarios;
    }

    public List<String> getMitigationActions() {
        return mitigationActions;
    }

    public String getExpectedImpact() {
        return expectedImpact;
    }

    public boolean isAdvisoryOnly() {
        return advisoryOnly;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }
}
