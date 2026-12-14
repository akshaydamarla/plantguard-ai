package com.plantguard.production.entity;

import com.plantguard.operations.inventory.entity.InventoryItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Material requirement and allocation for a production order mapped to {@code production_order_materials}.
 */
@Entity
@Table(
    name = "production_order_materials",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_order_material",
        columnNames = {"production_order_id", "inventory_item_id"}
    )
)
public class ProductionOrderMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "production_order_id", nullable = false)
    private ProductionOrder productionOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_item_id", nullable = false)
    private InventoryItem inventoryItem;

    @Column(name = "required_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal requiredQuantity;

    @Column(name = "allocated_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal allocatedQuantity = BigDecimal.ZERO;

    protected ProductionOrderMaterial() {
    }

    public ProductionOrderMaterial(
        ProductionOrder productionOrder,
        InventoryItem inventoryItem,
        BigDecimal requiredQuantity,
        BigDecimal allocatedQuantity
    ) {
        this.productionOrder = productionOrder;
        this.inventoryItem = inventoryItem;
        this.requiredQuantity = requiredQuantity;
        if (allocatedQuantity != null) {
            this.allocatedQuantity = allocatedQuantity;
        }
    }

    public UUID getId() {
        return id;
    }

    public ProductionOrder getProductionOrder() {
        return productionOrder;
    }

    public InventoryItem getInventoryItem() {
        return inventoryItem;
    }

    public BigDecimal getRequiredQuantity() {
        return requiredQuantity;
    }

    public void setRequiredQuantity(BigDecimal requiredQuantity) {
        this.requiredQuantity = requiredQuantity;
    }

    public BigDecimal getAllocatedQuantity() {
        return allocatedQuantity;
    }

    public void setAllocatedQuantity(BigDecimal allocatedQuantity) {
        this.allocatedQuantity = allocatedQuantity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProductionOrderMaterial other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
