package com.plantguard.risk.entity;

import com.plantguard.machine.entity.Machine;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Persisted deterministic risk evaluation with explainable contributing factors.
 */
@Entity
@Table(name = "risk_assessments")
public class RiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "machine_id")
    private Machine machine;

    @Column(name = "risk_score", nullable = false)
    private Short riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private RiskSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_risk_type", nullable = false, length = 40)
    private RiskType primaryRiskType;

    @Column(name = "revenue_at_risk", nullable = false, precision = 14, scale = 2)
    private BigDecimal revenueAtRisk = BigDecimal.ZERO;

    @Column(name = "explanation", nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    @OneToMany(mappedBy = "riskAssessment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RiskFactor> factors = new ArrayList<>();

    protected RiskAssessment() {
    }

    public RiskAssessment(
        Plant plant,
        ProductionLine productionLine,
        Machine machine,
        Short riskScore,
        RiskSeverity severity,
        RiskType primaryRiskType,
        BigDecimal revenueAtRisk,
        String explanation,
        Instant assessedAt
    ) {
        this.plant = plant;
        this.productionLine = productionLine;
        this.machine = machine;
        this.riskScore = riskScore;
        this.severity = severity;
        this.primaryRiskType = primaryRiskType;
        if (revenueAtRisk != null) {
            this.revenueAtRisk = revenueAtRisk;
        }
        this.explanation = explanation;
        this.assessedAt = assessedAt;
    }

    @PrePersist
    protected void onPersist() {
        if (this.assessedAt == null) {
            this.assessedAt = Instant.now();
        }
    }

    public void addFactor(RiskFactor factor) {
        factor.setRiskAssessment(this);
        this.factors.add(factor);
    }

    public UUID getId() {
        return id;
    }

    public Plant getPlant() {
        return plant;
    }

    public ProductionLine getProductionLine() {
        return productionLine;
    }

    public Machine getMachine() {
        return machine;
    }

    public Short getRiskScore() {
        return riskScore;
    }

    public RiskSeverity getSeverity() {
        return severity;
    }

    public RiskType getPrimaryRiskType() {
        return primaryRiskType;
    }

    public BigDecimal getRevenueAtRisk() {
        return revenueAtRisk;
    }

    public String getExplanation() {
        return explanation;
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }

    public List<RiskFactor> getFactors() {
        return factors;
    }
}
