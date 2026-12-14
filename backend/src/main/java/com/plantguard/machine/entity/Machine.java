package com.plantguard.machine.entity;

import com.plantguard.common.entity.BaseTimestampEntity;
import com.plantguard.production.entity.ProductionLine;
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
 * Physical machine operating on a production line mapped to {@code machines}.
 */
@Entity
@Table(
    name = "machines",
    uniqueConstraints = @UniqueConstraint(name = "uq_machine_code", columnNames = {"production_line_id", "code"})
)
public class Machine extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "machine_type", length = 100)
    private String machineType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private MachineStatus status = MachineStatus.IDLE;

    @Column(name = "criticality_level", nullable = false)
    private Short criticalityLevel = 3;

    protected Machine() {
    }

    public Machine(
        ProductionLine productionLine,
        String code,
        String name,
        String machineType,
        MachineStatus status,
        Short criticalityLevel
    ) {
        this.productionLine = productionLine;
        this.code = code;
        this.name = name;
        this.machineType = machineType;
        if (status != null) {
            this.status = status;
        }
        if (criticalityLevel != null) {
            this.criticalityLevel = criticalityLevel;
        }
    }

    public UUID getId() {
        return id;
    }

    public ProductionLine getProductionLine() {
        return productionLine;
    }

    public void setProductionLine(ProductionLine productionLine) {
        this.productionLine = productionLine;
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

    public String getMachineType() {
        return machineType;
    }

    public void setMachineType(String machineType) {
        this.machineType = machineType;
    }

    public MachineStatus getStatus() {
        return status;
    }

    public void setStatus(MachineStatus status) {
        this.status = status;
    }

    public Short getCriticalityLevel() {
        return criticalityLevel;
    }

    public void setCriticalityLevel(Short criticalityLevel) {
        this.criticalityLevel = criticalityLevel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Machine other)) {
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
        return "Machine{id=" + id + ", code='" + code + "', name='" + name + "', status=" + status + "}";
    }
}
