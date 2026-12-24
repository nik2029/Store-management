package com.storesphere.orders.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pos_shifts")
public class PosShiftEntity extends BaseAuditableEntity {

    @Column(name = "register_id", nullable = false)
    private UUID registerId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "cashier_id", nullable = false)
    private UUID cashierId;

    @Column(name = "opening_cash", nullable = false, precision = 19, scale = 4)
    private BigDecimal openingCash = BigDecimal.ZERO;

    @Column(name = "cash_sales", nullable = false, precision = 19, scale = 4)
    private BigDecimal cashSales = BigDecimal.ZERO;

    @Column(name = "upi_card_sales", nullable = false, precision = 19, scale = 4)
    private BigDecimal upiCardSales = BigDecimal.ZERO;

    @Column(name = "expected_cash", nullable = false, precision = 19, scale = 4)
    private BigDecimal expectedCash = BigDecimal.ZERO;

    @Column(name = "counted_cash", precision = 19, scale = 4)
    private BigDecimal countedCash;

    @Column(precision = 19, scale = 4)
    private BigDecimal discrepancy;

    @Column(nullable = false, length = 20)
    private String status = "OPEN";

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt = Instant.now();

    @Column(name = "closed_at")
    private Instant closedAt;

    public UUID getRegisterId() { return registerId; }
    public void setRegisterId(UUID registerId) { this.registerId = registerId; }
    public UUID getStoreId() { return storeId; }
    public void setStoreId(UUID storeId) { this.storeId = storeId; }
    public UUID getCashierId() { return cashierId; }
    public void setCashierId(UUID cashierId) { this.cashierId = cashierId; }
    public BigDecimal getOpeningCash() { return openingCash; }
    public void setOpeningCash(BigDecimal openingCash) { this.openingCash = openingCash; }
    public BigDecimal getCashSales() { return cashSales; }
    public void setCashSales(BigDecimal cashSales) { this.cashSales = cashSales; }
    public BigDecimal getUpiCardSales() { return upiCardSales; }
    public void setUpiCardSales(BigDecimal upiCardSales) { this.upiCardSales = upiCardSales; }
    public BigDecimal getExpectedCash() { return expectedCash; }
    public void setExpectedCash(BigDecimal expectedCash) { this.expectedCash = expectedCash; }
    public BigDecimal getCountedCash() { return countedCash; }
    public void setCountedCash(BigDecimal countedCash) { this.countedCash = countedCash; }
    public BigDecimal getDiscrepancy() { return discrepancy; }
    public void setDiscrepancy(BigDecimal discrepancy) { this.discrepancy = discrepancy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getOpenedAt() { return openedAt; }
    public void setOpenedAt(Instant openedAt) { this.openedAt = openedAt; }
    public Instant getClosedAt() { return closedAt; }
    public void setClosedAt(Instant closedAt) { this.closedAt = closedAt; }
}
