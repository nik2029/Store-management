package com.storesphere.reporting.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "purchase_summary_projections")
public class PurchaseSummaryProjectionEntity extends BaseAuditableEntity {

    @Column(name = "supplier_id", nullable = false, unique = true)
    private UUID supplierId;

    @Column(name = "po_count", nullable = false)
    private int poCount = 0;

    @Column(name = "total_spend", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalSpend = BigDecimal.ZERO;

    public UUID getSupplierId() { return supplierId; }
    public void setSupplierId(UUID supplierId) { this.supplierId = supplierId; }
    public int getPoCount() { return poCount; }
    public void setPoCount(int poCount) { this.poCount = poCount; }
    public BigDecimal getTotalSpend() { return totalSpend; }
    public void setTotalSpend(BigDecimal totalSpend) { this.totalSpend = totalSpend; }
}
