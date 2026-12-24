package com.storesphere.reporting.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

@Entity
@Table(name = "payment_summary_projections", uniqueConstraints = {
        @UniqueConstraint(name = "uq_pay_gw_method", columnNames = {"gateway", "method"})
})
public class PaymentSummaryProjectionEntity extends BaseAuditableEntity {

    @Column(nullable = false, length = 30)
    private String gateway;

    @Column(nullable = false, length = 30)
    private String method;

    @Column(name = "tx_count", nullable = false)
    private int txCount = 0;

    @Column(name = "captured_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal capturedAmount = BigDecimal.ZERO;

    @Column(name = "refunded_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    public String getGateway() { return gateway; }
    public void setGateway(String gateway) { this.gateway = gateway; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public int getTxCount() { return txCount; }
    public void setTxCount(int txCount) { this.txCount = txCount; }
    public BigDecimal getCapturedAmount() { return capturedAmount; }
    public void setCapturedAmount(BigDecimal capturedAmount) { this.capturedAmount = capturedAmount; }
    public BigDecimal getRefundedAmount() { return refundedAmount; }
    public void setRefundedAmount(BigDecimal refundedAmount) { this.refundedAmount = refundedAmount; }
}
