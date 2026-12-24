package com.storesphere.inventory.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_transfers")
public class StockTransferEntity extends BaseAuditableEntity {

    @Column(name = "transfer_number", nullable = false, unique = true, length = 50)
    private String transferNumber;

    @Column(name = "from_location_id", nullable = false)
    private UUID fromLocationId;

    @Column(name = "from_location_type", nullable = false, length = 20)
    private String fromLocationType = "WAREHOUSE";

    @Column(name = "to_location_id", nullable = false)
    private UUID toLocationId;

    @Column(name = "to_location_type", nullable = false, length = 20)
    private String toLocationType = "STORE";

    @Column(name = "variant_id")
    private UUID variantId;

    @Column(name = "sku", nullable = false, length = 80)
    private String sku;

    @Column(name = "quantity", nullable = false, precision = 19, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "IN_TRANSIT";

    @Column(name = "dispatched_at", nullable = false)
    private Instant dispatchedAt = Instant.now();

    @Column(name = "received_at")
    private Instant receivedAt;

    public String getTransferNumber() { return transferNumber; }
    public void setTransferNumber(String transferNumber) { this.transferNumber = transferNumber; }
    public UUID getFromLocationId() { return fromLocationId; }
    public void setFromLocationId(UUID fromLocationId) { this.fromLocationId = fromLocationId; }
    public String getFromLocationType() { return fromLocationType; }
    public void setFromLocationType(String fromLocationType) { this.fromLocationType = fromLocationType; }
    public UUID getToLocationId() { return toLocationId; }
    public void setToLocationId(UUID toLocationId) { this.toLocationId = toLocationId; }
    public String getToLocationType() { return toLocationType; }
    public void setToLocationType(String toLocationType) { this.toLocationType = toLocationType; }
    public UUID getVariantId() { return variantId; }
    public void setVariantId(UUID variantId) { this.variantId = variantId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getDispatchedAt() { return dispatchedAt; }
    public void setDispatchedAt(Instant dispatchedAt) { this.dispatchedAt = dispatchedAt; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
}
