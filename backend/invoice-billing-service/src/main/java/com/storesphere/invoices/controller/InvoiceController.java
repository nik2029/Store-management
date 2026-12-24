package com.storesphere.invoices.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.invoices.dto.InvoiceDtos.*;
import com.storesphere.invoices.service.InvoiceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/api/v1/invoices")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT','CASHIER','CUSTOMER')")
    public PagedResponse<InvoiceResponse> listInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "issuedAt,desc") String sort
    ) {
        return PagedResponse.from(invoiceService.listInvoices(page, size, sort));
    }

    @PostMapping({"/api/v1/invoices", "/internal/v1/invoices"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InvoiceResponse> generateInvoice(@Valid @RequestBody CreateInvoiceRequest request) {
        return ApiResponse.ok(invoiceService.generateInvoice(request));
    }

    @GetMapping("/api/v1/invoices/{id}")
    public ApiResponse<InvoiceResponse> getInvoice(@PathVariable UUID id) {
        return ApiResponse.ok(invoiceService.getInvoice(id));
    }

    @GetMapping(value = "/api/v1/invoices/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadPdf(@PathVariable UUID id) {
        byte[] pdf = invoiceService.renderInvoicePdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=invoice-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/api/v1/invoices/{id}/email")
    public ApiResponse<Void> emailInvoice(
            @PathVariable UUID id,
            @RequestBody(required = false) EmailInvoiceRequest request
    ) {
        invoiceService.sendInvoiceEmail(id, request != null ? request.recipientEmail() : null);
        return ApiResponse.accepted("Invoice email queued.");
    }

    @PostMapping("/api/v1/invoices/{id}/credit-note")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<NoteResponse> createCreditNote(
            @PathVariable UUID id,
            @Valid @RequestBody CreateNoteRequest request
    ) {
        return ApiResponse.ok(invoiceService.issueNote(id, "CREDIT", request));
    }

    @PostMapping("/api/v1/invoices/{id}/debit-note")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<NoteResponse> createDebitNote(
            @PathVariable UUID id,
            @Valid @RequestBody CreateNoteRequest request
    ) {
        return ApiResponse.ok(invoiceService.issueNote(id, "DEBIT", request));
    }

    @GetMapping("/api/v1/invoices/tax-rules")
    public ApiResponse<List<TaxRuleResponse>> taxRules() {
        return ApiResponse.ok(invoiceService.listTaxRules());
    }

    @PutMapping("/api/v1/invoices/tax-rules")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','ACCOUNTANT')")
    public ApiResponse<TaxRuleResponse> upsertTaxRule(@Valid @RequestBody CreateTaxRuleRequest request) {
        return ApiResponse.ok(invoiceService.upsertTaxRule(request));
    }
}
