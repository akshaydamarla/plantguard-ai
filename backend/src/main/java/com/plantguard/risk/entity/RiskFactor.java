package com.plantguard.risk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Individual explainable factor contributing points to a {@link RiskAssessment}.
 */
@Entity
@Table(name = "risk_factors")
public class RiskFactor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "risk_assessment_id", nullable = false)
    private RiskAssessment riskAssessment;

    @Column(name = "category", nullable = false, length = 40)
    private String category;

    @Column(name = "points", nullable = false)
    private Short points;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "metric_value", length = 120)
    private String metricValue;

    protected RiskFactor() {
    }

    public RiskFactor(String category, Short points, String description, String metricValue) {
        this.category = category;
        this.points = points;
        this.description = description;
        this.metricValue = metricValue;
    }

    void setRiskAssessment(RiskAssessment riskAssessment) {
        this.riskAssessment = riskAssessment;
    }

    public UUID getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public Short getPoints() {
        return points;
    }

    public String getDescription() {
        return description;
    }

    public String getMetricValue() {
        return metricValue;
    }
}
