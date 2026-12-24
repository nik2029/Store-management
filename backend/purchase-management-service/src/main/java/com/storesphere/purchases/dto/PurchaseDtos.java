package com.storesphere.purchases.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PurchaseDtos {

    private PurchaseDtos() {}

    public record PurchaseItemRequest(
            UUID variantId,
            @NotBlank String sku,
            @NotBlank String productName,
            @NotNull @DecimalMin("0.001") BigDecimal orderedQty,
            @NotNull @DecimalMin("0.0001") BigDecimal unitCost,
            BigDecimal taxRate
    ) {}

    public record CreatePurchaseOrderRequest(
            @NotNull UUID supplierId,
            @NotNull UUID destinationId,
            String destinationType,
            LocalDate expectedDate,
            String notes,
            @NotEmpty @Valid List<PurchaseItemRequest> items
    ) {}

    public record RejectPurchaseOrderRequest(
            @NotBlank String reason
    ) {}

    public record GrnLineRequest(
            @NotBlank String sku,
            @NotNull @DecimalMin("0.001") BigDecimal receivedQty,
            String batchNumber
    ) {}

    public record CreateGrnRequest(
            String notes,
            @NotEmpty @Valid List<GrnLineRequest> items
    ) {}

    public record CreatePurchaseReturnRequest(
            @NotNull UUID poId,
            @NotBlank String sku,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotBlank String reason
    ) {}

    public record PurchaseItemResponse(
            UUID id,
            UUID variantId,
            String sku,
            String productName,
            BigDecimal orderedQty,
            BigDecimal receivedQty,
            BigDecimal unitCost,
            BigDecimal taxRate
    ) {}

    public record PurchaseOrderResponse(
            UUID id,
            String poNumber,
            UUID supplierId,
            UUID destinationId,
            String destinationType,
            String status,
            boolean requiresL2Approval,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            LocalDate expectedDate,
            UUID approvedBy,
            Instant approvedAt,
            List<PurchaseItemResponse> items
    ) {}

    public record GrnResponse(
            UUID id,
            String grnNumber,
            UUID poId,
            BigDecimal receivedTotalAmount,
            Instant receivedAt,
            String notes
    ) {}

    public record PurchaseReturnResponse(
            UUID id,
            String returnNumber,
            UUID poId,
            UUID supplierId,
            String sku,
            BigDecimal quantity,
            BigDecimal returnAmount,
            String reason
    ) {}
}
