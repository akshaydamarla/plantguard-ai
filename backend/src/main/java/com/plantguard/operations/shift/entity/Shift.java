package com.plantguard.operations.shift.entity;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/**
 * Scheduled or active work shift for a manufacturing plant mapped to {@code shifts}.
 */
@Entity
@Table(
    name = "shifts",
    uniqueConstraints = @UniqueConstraint(name = "uq_plant_shift", columnNames = {"plant_id", "shift_code", "starts_at"})
)
public class Shift {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @Column(name = "shift_code", nullable = false, length = 30)
    private String shiftCode;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "supervisor_name", length = 150)
    private String supervisorName;

    @Column(name = "planned_operator_count", nullable = false)
    private Integer plannedOperatorCount = 0;

    @Column(name = "actual_operator_count", nullable = false)
    private Integer actualOperatorCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ShiftStatus status = ShiftStatus.SCHEDULED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Shift() {
    }

    public Shift(
        Plant plant,
        String shiftCode,
        Instant startsAt,
        Instant endsAt,
        String supervisorName,
        Integer plannedOperatorCount,
        Integer actualOperatorCount,
        ShiftStatus status
    ) {
        this.plant = plant;
        this.shiftCode = shiftCode;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.supervisorName = supervisorName;
        if (plannedOperatorCount != null) {
            this.plannedOperatorCount = plannedOperatorCount;
        }
        if (actualOperatorCount != null) {
            this.actualOperatorCount = actualOperatorCount;
        }
        if (status != null) {
            this.status = status;
        }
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

    public Plant getPlant() {
        return plant;
    }

    public String getShiftCode() {
        return shiftCode;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public String getSupervisorName() {
        return supervisorName;
    }

    public void setSupervisorName(String supervisorName) {
        this.supervisorName = supervisorName;
    }

    public Integer getPlannedOperatorCount() {
        return plannedOperatorCount;
    }

    public void setPlannedOperatorCount(Integer plannedOperatorCount) {
        this.plannedOperatorCount = plannedOperatorCount;
    }

    public Integer getActualOperatorCount() {
        return actualOperatorCount;
    }

    public void setActualOperatorCount(Integer actualOperatorCount) {
        this.actualOperatorCount = actualOperatorCount;
    }

    public ShiftStatus getStatus() {
        return status;
    }

    public void setStatus(ShiftStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Shift other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
