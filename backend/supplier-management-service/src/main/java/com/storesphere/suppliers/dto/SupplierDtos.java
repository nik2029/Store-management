package com.storesphere.suppliers.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SupplierDtos {

    private SupplierDtos() {}

    public record CreateSupplierRequest(
            @NotBlank String code,
            @NotBlank String legalName,
            @NotBlank String gstin,
            @NotBlank String contactName,
            @NotBlank @Email String email,
            @NotBlank String phone,
            @NotBlank String city,
            @NotBlank String stateCode
    ) {}

    public record UpdateSupplierRequest(
            String contactName,
            String email,
            String phone,
            String city,
            String kycStatus,
            String status
    ) {}

    public record AddSupplierCatalogItemRequest(
            UUID variantId,
            @NotBlank String sku,
            String supplierSku,
            @NotBlank String productName,
            @NotNull @DecimalMin("0.0001") BigDecimal unitCost,
            Integer leadTimeDays,
            BigDecimal minOrderQty
    ) {}

    public record RecordPayableRequest(
            @NotBlank String referenceNumber,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            String notes
    ) {}

    public record RecordSupplierPaymentRequest(
            String paymentRef,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank String method,
            String notes
    ) {}

    public record SupplierCatalogItemResponse(
            UUID id,
            UUID supplierId,
            UUID variantId,
            String sku,
            String supplierSku,
            String productName,
            BigDecimal unitCost,
            int leadTimeDays,
            BigDecimal minOrderQty
    ) {}

    public record LedgerEntryResponse(
            UUID id,
            String entryType,
            String referenceNumber,
            BigDecimal debitAmount,
            BigDecimal creditAmount,
            BigDecimal balanceAfter,
            String notes,
            Instant createdAt
    ) {}

    public record SupplierPaymentResponse(
            UUID id,
            UUID supplierId,
            String paymentRef,
            BigDecimal amount,
            String method,
            Instant paidAt,
            String notes
    ) {}

    public record SupplierPerformanceResponse(
            UUID supplierId,
            String code,
            String legalName,
            BigDecimal ratingScore,
            BigDecimal onTimePct,
            BigDecimal totalPurchases,
            BigDecimal totalPaid,
            BigDecimal outstandingBalance,
            int catalogSkuCount
    ) {}

    public record SupplierResponse(
            UUID id,
            String code,
            String legalName,
            String gstin,
            String contactName,
            String email,
            String phone,
            String city,
            String stateCode,
            String kycStatus,
            BigDecimal ratingScore,
            BigDecimal onTimePct,
            BigDecimal outstandingBalance,
            String status,
            List<SupplierCatalogItemResponse> catalog
    ) {}
}
