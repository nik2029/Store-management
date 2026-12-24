package com.storesphere.inventory.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "inventory_items", uniqueConstraints = {
        @UniqueConstraint(name = "uq_inventory_location_sku", columnNames = {"location_id", "sku"})
})
public class InventoryItemEntity extends BaseAuditableEntity {

    @Column(name = "location_id", nullable = false)
    private UUID locationId;

    @Column(name = "location_type", nullable = false, length = 20)
    private String locationType = "STORE";

    @Column(name = "variant_id")
    private UUID variantId;

    @Column(name = "sku", nullable = false, length = 80)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName = "";

    @Column(name = "on_hand_qty", nullable = false, precision = 19, scale = 3)
    private BigDecimal onHandQty = BigDecimal.ZERO;

    @Column(name = "reserved_qty", nullable = false, precision = 19, scale = 3)
    private BigDecimal reservedQty = BigDecimal.ZERO;

    @Column(name = "avg_unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal avgUnitCost = BigDecimal.ZERO;

    @Column(name = "reorder_point", nullable = false)
    private int reorderPoint = 10;

    @Column(name = "allow_negative_stock", nullable = false)
    private boolean allowNegativeStock = false;

    public BigDecimal getAvailableQty() {
        return onHandQty.subtract(reservedQty);
    }

    public UUID getLocationId() { return locationId; }
    public void setLocationId(UUID locationId) { this.locationId = locationId; }
    public String getLocationType() { return locationType; }
    public void setLocationType(String locationType) { this.locationType = locationType; }
    public UUID getVariantId() { return variantId; }
    public void setVariantId(UUID variantId) { this.variantId = variantId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getOnHandQty() { return onHandQty; }
    public void setOnHandQty(BigDecimal onHandQty) { this.onHandQty = onHandQty; }
    public BigDecimal getReservedQty() { return reservedQty; }
    public void setReservedQty(BigDecimal reservedQty) { this.reservedQty = reservedQty; }
    public BigDecimal getAvgUnitCost() { return avgUnitCost; }
    public void setAvgUnitCost(BigDecimal avgUnitCost) { this.avgUnitCost = avgUnitCost; }
    public int getReorderPoint() { return reorderPoint; }
    public void setReorderPoint(int reorderPoint) { this.reorderPoint = reorderPoint; }
    public boolean isAllowNegativeStock() { return allowNegativeStock; }
    public void setAllowNegativeStock(boolean allowNegativeStock) { this.allowNegativeStock = allowNegativeStock; }
}
