package com.plantguard.operations.inventory.entity;

import com.plantguard.plant.entity.Plant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Raw material or component stock tracked per plant mapped to {@code inventory_items}.
 */
@Entity
@Table(
    name = "inventory_items",
    uniqueConstraints = @UniqueConstraint(name = "uq_plant_material", columnNames = {"plant_id", "material_code"})
)
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @Column(name = "material_code", nullable = false, length = 80)
    private String materialCode;

    @Column(name = "material_name", nullable = false, length = 150)
    private String materialName;

    @Column(name = "unit_of_measure", nullable = false, length = 30)
    private String unitOfMeasure;

    @Column(name = "on_hand_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal onHandQuantity = BigDecimal.ZERO;

    @Column(name = "reserved_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal reservedQuantity = BigDecimal.ZERO;

    @Column(name = "reorder_level", nullable = false, precision = 14, scale = 3)
    private BigDecimal reorderLevel = BigDecimal.ZERO;

    @Column(name = "supplier_name", length = 150)
    private String supplierName;

    @Column(name = "expected_restock_at")
    private Instant expectedRestockAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InventoryItem() {
    }

    public InventoryItem(
        Plant plant,
        String materialCode,
        String materialName,
        String unitOfMeasure,
        BigDecimal onHandQuantity,
        BigDecimal reservedQuantity,
        BigDecimal reorderLevel,
        String supplierName,
        Instant expectedRestockAt
    ) {
        this.plant = plant;
        this.materialCode = materialCode;
        this.materialName = materialName;
        this.unitOfMeasure = unitOfMeasure;
        if (onHandQuantity != null) {
            this.onHandQuantity = onHandQuantity;
        }
        if (reservedQuantity != null) {
            this.reservedQuantity = reservedQuantity;
        }
        if (reorderLevel != null) {
            this.reorderLevel = reorderLevel;
        }
        this.supplierName = supplierName;
        this.expectedRestockAt = expectedRestockAt;
    }

    @PrePersist
    @PreUpdate
    protected void touchUpdatedAt() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Plant getPlant() {
        return plant;
    }

    public String getMaterialCode() {
        return materialCode;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public String getUnitOfMeasure() {
        return unitOfMeasure;
    }

    public void setUnitOfMeasure(String unitOfMeasure) {
        this.unitOfMeasure = unitOfMeasure;
    }

    public BigDecimal getOnHandQuantity() {
        return onHandQuantity;
    }

    public void setOnHandQuantity(BigDecimal onHandQuantity) {
        this.onHandQuantity = onHandQuantity;
    }

    public BigDecimal getReservedQuantity() {
        return reservedQuantity;
    }

    public void setReservedQuantity(BigDecimal reservedQuantity) {
        this.reservedQuantity = reservedQuantity;
    }

    public BigDecimal getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(BigDecimal reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public Instant getExpectedRestockAt() {
        return expectedRestockAt;
    }

    public void setExpectedRestockAt(Instant expectedRestockAt) {
        this.expectedRestockAt = expectedRestockAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public BigDecimal getAvailableQuantity() {
        return onHandQuantity.subtract(reservedQuantity);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InventoryItem other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
