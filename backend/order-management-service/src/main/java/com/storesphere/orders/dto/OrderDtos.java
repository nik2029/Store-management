package com.storesphere.orders.dto;

import com.storesphere.orders.entity.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderDtos {

    private OrderDtos() {}

    public record OrderItemRequest(
            UUID variantId,
            @NotBlank String sku,
            String productName,
            String hsnCode,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @DecimalMin("0.00") BigDecimal unitPrice,
            BigDecimal gstRate
    ) {}

    public record CreateOrderRequest(
            @NotNull UUID storeId,
            UUID customerId,
            String customerName,
            String customerStateCode,
            String storeStateCode,
            @NotBlank String channel,
            String couponCode,
            BigDecimal discountAmount,
            String paymentMethod,
            String idempotencyKey,
            @NotEmpty @Valid List<OrderItemRequest> items
    ) {}

    public record TransitionOrderRequest(
            @NotNull OrderStatus targetStatus,
            String trackingNumber,
            String reason
    ) {}

    public record CancelOrderRequest(
            String reason
    ) {}

    public record PartialCancelLine(
            @NotBlank String sku,
            @NotNull @DecimalMin("0.001") BigDecimal cancelQty
    ) {}

    public record PartialCancelRequest(
            String reason,
            @NotEmpty @Valid List<PartialCancelLine> items
    ) {}

    public record ReturnOrderRequest(
            @NotBlank String reason
    ) {}

    public record CreatePosRegisterRequest(
            @NotNull UUID storeId,
            @NotBlank String registerCode,
            @NotBlank String label
    ) {}

    public record OpenPosShiftRequest(
            @NotNull @DecimalMin("0.00") BigDecimal openingCash
    ) {}

    public record ClosePosShiftRequest(
            @NotNull @DecimalMin("0.00") BigDecimal countedCash
    ) {}

    public record PosCheckoutRequest(
            @NotNull UUID shiftId,
            UUID customerId,
            String customerName,
            String customerStateCode,
            String storeStateCode,
            String couponCode,
            BigDecimal discountAmount,
            @NotBlank String paymentMethod,
            String idempotencyKey,
            @NotEmpty @Valid List<OrderItemRequest> items
    ) {}

    public record OrderItemResponse(
            UUID id,
            UUID variantId,
            String sku,
            String productName,
            String hsnCode,
            BigDecimal quantity,
            BigDecimal cancelledQty,
            BigDecimal unitPrice,
            BigDecimal gstRate,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal lineTotal
    ) {}

    public record StatusHistoryResponse(
            String fromStatus,
            String toStatus,
            String reason,
            UUID actorId,
            Instant changedAt
    ) {}

    public record OrderResponse(
            UUID id,
            String orderNumber,
            UUID storeId,
            UUID customerId,
            String customerName,
            String channel,
            OrderStatus status,
            String idempotencyKey,
            String couponCode,
            String paymentMethod,
            String trackingNumber,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal grandTotal,
            Instant createdAt,
            List<OrderItemResponse> items,
            List<StatusHistoryResponse> history
    ) {}

    public record PosRegisterResponse(
            UUID id,
            UUID storeId,
            String registerCode,
            String label,
            boolean active
    ) {}

    public record PosShiftResponse(
            UUID id,
            UUID registerId,
            UUID storeId,
            UUID cashierId,
            BigDecimal openingCash,
            BigDecimal cashSales,
            BigDecimal upiCardSales,
            BigDecimal expectedCash,
            BigDecimal countedCash,
            BigDecimal discrepancy,
            String status,
            Instant openedAt,
            Instant closedAt
    ) {}
}
