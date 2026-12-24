package com.storesphere.payments.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {}

    public record CreatePaymentIntentRequest(
            @NotNull UUID orderId,
            String orderNumber,
            UUID storeId,
            @NotBlank String gateway,
            @NotBlank String method,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            String currency,
            String idempotencyKey
    ) {}

    public record VerifyPaymentRequest(
            @NotBlank String gatewayOrderId,
            @NotBlank String gatewayPaymentId,
            @NotBlank String signature
    ) {}

    public record CashPaymentRequest(
            @NotNull UUID orderId,
            String orderNumber,
            UUID storeId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            String idempotencyKey
    ) {}

    public record RefundPaymentRequest(
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank String reason,
            String idempotencyKey
    ) {}

    public record PaymentResponse(
            UUID id,
            String transactionRef,
            UUID orderId,
            String orderNumber,
            UUID storeId,
            String gateway,
            String method,
            String gatewayOrderId,
            String gatewayPaymentId,
            String idempotencyKey,
            BigDecimal amount,
            BigDecimal refundedAmount,
            String currency,
            String status,
            boolean webhookVerified,
            String clientSecretOrKey,
            Instant createdAt
    ) {}

    public record RefundResponse(
            UUID id,
            UUID paymentId,
            String refundRef,
            String idempotencyKey,
            BigDecimal amount,
            String reason,
            String status
    ) {}

    public record WebhookAckResponse(
            boolean processed,
            boolean duplicate,
            String providerEventId,
            String status
    ) {}

    public record ReconciliationSummaryResponse(
            long totalTransactions,
            long capturedCount,
            long pendingCount,
            long failedCount,
            long refundedCount,
            BigDecimal capturedAmount,
            BigDecimal refundedAmount,
            long verifiedWebhookCount
    ) {}
}
