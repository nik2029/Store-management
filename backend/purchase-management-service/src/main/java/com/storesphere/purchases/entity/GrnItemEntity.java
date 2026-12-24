package com.storesphere.purchases.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "grn_items")
public class GrnItemEntity extends BaseAuditableEntity {

    @Column(name = "grn_id", nullable = false)
    private UUID grnId;

    @Column(name = "po_item_id", nullable = false)
    private UUID poItemId;

    @Column(nullable = false, length = 80)
    private String sku;

    @Column(name = "received_qty", nullable = false, precision = 19, scale = 3)
    private BigDecimal receivedQty;

    @Column(name = "unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCost;

    @Column(name = "batch_number", length = 80)
    private String batchNumber;

    public UUID getGrnId() { return grnId; }
    public void setGrnId(UUID grnId) { this.grnId = grnId; }
    public UUID getPoItemId() { return poItemId; }
    public void setPoItemId(UUID poItemId) { this.poItemId = poItemId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public BigDecimal getReceivedQty() { return receivedQty; }
    public void setReceivedQty(BigDecimal receivedQty) { this.receivedQty = receivedQty; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
}
