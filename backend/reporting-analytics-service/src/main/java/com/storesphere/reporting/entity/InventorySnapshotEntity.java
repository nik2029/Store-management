package com.storesphere.reporting.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "inventory_snapshots", uniqueConstraints = {
        @UniqueConstraint(name = "uq_inv_snap_loc_sku", columnNames = {"location_id", "sku"})
})
public class InventorySnapshotEntity extends BaseAuditableEntity {

    @Column(name = "location_id", nullable = false)
    private UUID locationId;

    @Column(nullable = false, length = 80)
    private String sku;

    @Column(name = "available_qty", nullable = false, precision = 19, scale = 3)
    private BigDecimal availableQty = BigDecimal.ZERO;

    @Column(name = "valuation_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal valuationAmount = BigDecimal.ZERO;

    @Column(name = "low_stock", nullable = false)
    private boolean lowStock = false;

    public UUID getLocationId() { return locationId; }
    public void setLocationId(UUID locationId) { this.locationId = locationId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public BigDecimal getAvailableQty() { return availableQty; }
    public void setAvailableQty(BigDecimal availableQty) { this.availableQty = availableQty; }
    public BigDecimal getValuationAmount() { return valuationAmount; }
    public void setValuationAmount(BigDecimal valuationAmount) { this.valuationAmount = valuationAmount; }
    public boolean isLowStock() { return lowStock; }
    public void setLowStock(boolean lowStock) { this.lowStock = lowStock; }
}
