package com.storesphere.purchases.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "goods_received_notes")
public class GoodsReceivedNoteEntity extends BaseAuditableEntity {

    @Column(name = "grn_number", nullable = false, unique = true, length = 50)
    private String grnNumber;

    @Column(name = "po_id", nullable = false)
    private UUID poId;

    @Column(name = "received_total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal receivedTotalAmount = BigDecimal.ZERO;

    @Column(name = "received_by")
    private UUID receivedBy;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Column(length = 400)
    private String notes;

    public String getGrnNumber() { return grnNumber; }
    public void setGrnNumber(String grnNumber) { this.grnNumber = grnNumber; }
    public UUID getPoId() { return poId; }
    public void setPoId(UUID poId) { this.poId = poId; }
    public BigDecimal getReceivedTotalAmount() { return receivedTotalAmount; }
    public void setReceivedTotalAmount(BigDecimal receivedTotalAmount) { this.receivedTotalAmount = receivedTotalAmount; }
    public UUID getReceivedBy() { return receivedBy; }
    public void setReceivedBy(UUID receivedBy) { this.receivedBy = receivedBy; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
