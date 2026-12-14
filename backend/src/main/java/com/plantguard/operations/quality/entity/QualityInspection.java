package com.plantguard.operations.quality.entity;

import com.plantguard.machine.entity.Machine;
import com.plantguard.production.entity.ProductionLine;
import com.plantguard.production.entity.ProductionOrder;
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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Quality control inspection measurement and defect count mapped to {@code quality_inspections}.
 */
@Entity
@Table(name = "quality_inspections")
public class QualityInspection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_order_id")
    private ProductionOrder productionOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "machine_id")
    private Machine machine;

    @Column(name = "inspected_at", nullable = false)
    private Instant inspectedAt;

    @Column(name = "characteristic_name", nullable = false, length = 150)
    private String characteristicName;

    @Column(name = "measured_value", nullable = false, precision = 14, scale = 4)
    private BigDecimal measuredValue;

    @Column(name = "unit_of_measure", length = 30)
    private String unitOfMeasure;

    @Column(name = "lower_spec_limit", precision = 14, scale = 4)
    private BigDecimal lowerSpecLimit;

    @Column(name = "upper_spec_limit", precision = 14, scale = 4)
    private BigDecimal upperSpecLimit;

    @Column(name = "sample_size", nullable = false)
    private Integer sampleSize;

    @Column(name = "defective_units", nullable = false)
    private Integer defectiveUnits = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "inspection_result", nullable = false, length = 20)
    private InspectionResult inspectionResult;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected QualityInspection() {
    }

    public QualityInspection(
        ProductionOrder productionOrder,
        ProductionLine productionLine,
        Machine machine,
        Instant inspectedAt,
        String characteristicName,
        BigDecimal measuredValue,
        String unitOfMeasure,
        BigDecimal lowerSpecLimit,
        BigDecimal upperSpecLimit,
        Integer sampleSize,
        Integer defectiveUnits,
        InspectionResult inspectionResult,
        String notes
    ) {
        this.productionOrder = productionOrder;
        this.productionLine = productionLine;
        this.machine = machine;
        this.inspectedAt = inspectedAt;
        this.characteristicName = characteristicName;
        this.measuredValue = measuredValue;
        this.unitOfMeasure = unitOfMeasure;
        this.lowerSpecLimit = lowerSpecLimit;
        this.upperSpecLimit = upperSpecLimit;
        this.sampleSize = sampleSize;
        if (defectiveUnits != null) {
            this.defectiveUnits = defectiveUnits;
        }
        this.inspectionResult = inspectionResult;
        this.notes = notes;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public ProductionOrder getProductionOrder() {
        return productionOrder;
    }

    public ProductionLine getProductionLine() {
        return productionLine;
    }

    public Machine getMachine() {
        return machine;
    }

    public Instant getInspectedAt() {
        return inspectedAt;
    }

    public String getCharacteristicName() {
        return characteristicName;
    }

    public BigDecimal getMeasuredValue() {
        return measuredValue;
    }

    public String getUnitOfMeasure() {
        return unitOfMeasure;
    }

    public BigDecimal getLowerSpecLimit() {
        return lowerSpecLimit;
    }

    public BigDecimal getUpperSpecLimit() {
        return upperSpecLimit;
    }

    public Integer getSampleSize() {
        return sampleSize;
    }

    public Integer getDefectiveUnits() {
        return defectiveUnits;
    }

    public InspectionResult getInspectionResult() {
        return inspectionResult;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof QualityInspection other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
