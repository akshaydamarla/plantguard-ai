package com.plantguard.incident.entity;

import com.plantguard.common.entity.BaseTimestampEntity;
import com.plantguard.machine.entity.Machine;
import com.plantguard.plant.entity.Plant;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.risk.entity.RiskAssessment;
import com.plantguard.risk.entity.RiskSeverity;
import com.plantguard.risk.entity.RiskType;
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
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "risk_alerts")
public class RiskAlert extends BaseTimestampEntity {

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "risk_assessment_id", nullable = false)
    private RiskAssessment riskAssessment;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_type", nullable = false, length = 40)
    private RiskType riskType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private RiskSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AlertStatus status = AlertStatus.OPEN;

    @Column(name = "priority_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal priorityScore = BigDecimal.ZERO;

    @Column(name = "headline", nullable = false, length = 255)
    private String headline;

    protected RiskAlert() {
    }

    public RiskAlert(
        Plant plant,
        ProductionLine productionLine,
        Machine machine,
        RiskAssessment riskAssessment,
        RiskType riskType,
        RiskSeverity severity,
        BigDecimal priorityScore,
        String headline
    ) {
        this.plant = plant;
        this.productionLine = productionLine;
        this.machine = machine;
        this.riskAssessment = riskAssessment;
        this.riskType = riskType;
        this.severity = severity;
        if (priorityScore != null) {
            this.priorityScore = priorityScore;
        }
        this.headline = headline;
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

    public RiskAssessment getRiskAssessment() {
        return riskAssessment;
    }

    public RiskType getRiskType() {
        return riskType;
    }

    public RiskSeverity getSeverity() {
        return severity;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public void setStatus(AlertStatus status) {
        this.status = status;
    }

    public BigDecimal getPriorityScore() {
        return priorityScore;
    }

    public String getHeadline() {
        return headline;
    }
}
