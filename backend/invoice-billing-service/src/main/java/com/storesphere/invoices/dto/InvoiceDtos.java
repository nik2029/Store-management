package com.storesphere.invoices.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class InvoiceDtos {

    private InvoiceDtos() {}

    public record InvoiceLineRequest(
            @NotBlank String sku,
            @NotBlank String productName,
            String hsnCode,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
            boolean taxInclusive,
            @NotNull @DecimalMin("0.00") BigDecimal gstRate
    ) {}

    public record CreateInvoiceRequest(
            @NotNull UUID orderId,
            @NotBlank String orderNumber,
            @NotNull UUID storeId,
            String storeName,
            @NotBlank String storeGstin,
            @NotBlank String storeStateCode,
            UUID customerId,
            @NotBlank String customerName,
            String customerEmail,
            String customerGstin,
            @NotBlank String customerStateCode,
            BigDecimal discountTotal,
            @NotEmpty @Valid List<InvoiceLineRequest> items
    ) {}

    public record CreateNoteRequest(
            @NotNull @DecimalMin("0.01") BigDecimal taxableAmount,
            @NotNull @DecimalMin("0.00") BigDecimal gstRate,
            @NotBlank String reason
    ) {}

    public record EmailInvoiceRequest(
            String recipientEmail
    ) {}

    public record CreateTaxRuleRequest(
            @NotBlank String hsnCode,
            @NotBlank String description,
            @NotNull @DecimalMin("0.00") BigDecimal gstRate
    ) {}

    public record InvoiceLineResponse(
            UUID id,
            String sku,
            String productName,
            String hsnCode,
            BigDecimal quantity,
            BigDecimal unitPrice,
            boolean taxInclusive,
            BigDecimal gstRate,
            BigDecimal taxableValue,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal lineTotal
    ) {}

    public record NoteResponse(
            UUID id,
            String noteNumber,
            UUID invoiceId,
            String noteType,
            BigDecimal taxableAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalAmount,
            String reason,
            Instant createdAt
    ) {}

    public record InvoiceResponse(
            UUID id,
            String invoiceNumber,
            UUID orderId,
            String orderNumber,
            UUID storeId,
            String storeName,
            String storeGstin,
            String storeStateCode,
            UUID customerId,
            String customerName,
            String customerGstin,
            String customerStateCode,
            String supplyType,
            BigDecimal taxableValue,
            BigDecimal cgstTotal,
            BigDecimal sgstTotal,
            BigDecimal igstTotal,
            BigDecimal discountTotal,
            BigDecimal grandTotal,
            String pdfS3Key,
            Instant issuedAt,
            List<InvoiceLineResponse> lines,
            List<NoteResponse> notes
    ) {}

    public record TaxRuleResponse(
            UUID id,
            String hsnCode,
            String description,
            BigDecimal gstRate
    ) {}
}
