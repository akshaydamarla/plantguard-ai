package com.plantguard.production.entity;

import com.plantguard.common.entity.BaseTimestampEntity;
import com.plantguard.plant.entity.Plant;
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
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

/**
 * Production line within a manufacturing plant mapped to {@code production_lines}.
 */
@Entity
@Table(
    name = "production_lines",
    uniqueConstraints = @UniqueConstraint(name = "uq_production_line_code", columnNames = {"plant_id", "code"})
)
public class ProductionLine extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ProductionLineStatus status = ProductionLineStatus.IDLE;

    @Column(name = "target_output_per_hour", nullable = false)
    private Integer targetOutputPerHour = 0;

    protected ProductionLine() {
    }

    public ProductionLine(Plant plant, String code, String name, ProductionLineStatus status, Integer targetOutputPerHour) {
        this.plant = plant;
        this.code = code;
        this.name = name;
        if (status != null) {
            this.status = status;
        }
        if (targetOutputPerHour != null) {
            this.targetOutputPerHour = targetOutputPerHour;
        }
    }

    public UUID getId() {
        return id;
    }

    public Plant getPlant() {
        return plant;
    }

    public void setPlant(Plant plant) {
        this.plant = plant;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ProductionLineStatus getStatus() {
        return status;
    }

    public void setStatus(ProductionLineStatus status) {
        this.status = status;
    }

    public Integer getTargetOutputPerHour() {
        return targetOutputPerHour;
    }

    public void setTargetOutputPerHour(Integer targetOutputPerHour) {
        this.targetOutputPerHour = targetOutputPerHour;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProductionLine other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "ProductionLine{id=" + id + ", code='" + code + "', name='" + name + "', status=" + status + "}";
    }
}
