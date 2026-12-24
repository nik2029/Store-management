package com.storesphere.warehouse.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(name = "warehouse_bins", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"warehouse_id", "bin_code"})
})
public class WarehouseBinEntity extends BaseAuditableEntity {

    @Column(name = "warehouse_id", nullable = false)
    private UUID warehouseId;

    @Column(nullable = false, length = 60)
    private String zone;

    @Column(nullable = false, length = 60)
    private String aisle;

    @Column(name = "bin_code", nullable = false, length = 60)
    private String binCode;

    @Column(name = "max_capacity", nullable = false)
    private int maxCapacity;

    @Column(name = "current_qty", nullable = false)
    private int currentQty = 0;

    @Column(length = 80)
    private String sku;

    public UUID getWarehouseId() { return warehouseId; }
    public void setWarehouseId(UUID warehouseId) { this.warehouseId = warehouseId; }
    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }
    public String getAisle() { return aisle; }
    public void setAisle(String aisle) { this.aisle = aisle; }
    public String getBinCode() { return binCode; }
    public void setBinCode(String binCode) { this.binCode = binCode; }
    public int getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; }
    public int getCurrentQty() { return currentQty; }
    public void setCurrentQty(int currentQty) { this.currentQty = currentQty; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
}
