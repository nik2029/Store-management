package com.storesphere.invoices.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "invoice_sequences")
public class InvoiceSequenceEntity {

    @Id
    @Column(name = "sequence_key", nullable = false, length = 20)
    private String sequenceKey;

    @Column(name = "next_val", nullable = false)
    private long nextVal = 1L;

    public String getSequenceKey() { return sequenceKey; }
    public void setSequenceKey(String sequenceKey) { this.sequenceKey = sequenceKey; }
    public long getNextVal() { return nextVal; }
    public void setNextVal(long nextVal) { this.nextVal = nextVal; }
}
