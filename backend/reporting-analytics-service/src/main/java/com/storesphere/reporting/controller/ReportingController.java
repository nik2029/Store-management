package com.storesphere.reporting.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.reporting.dto.ReportingDtos.*;
import com.storesphere.reporting.service.ReportingService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/api/v1/reports/dashboard")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT')")
    public ApiResponse<DashboardReportResponse> dashboard(@RequestParam(required = false) UUID storeId) {
        return ApiResponse.ok(reportingService.getDashboard(storeId));
    }

    @GetMapping("/api/v1/reports/sales")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT')")
    public ApiResponse<List<SalesDailyRow>> sales(@RequestParam(required = false) UUID storeId) {
        return ApiResponse.ok(reportingService.getSalesReport(storeId));
    }

    @GetMapping("/api/v1/reports/products")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT')")
    public ApiResponse<List<ProductPerformanceRow>> products() {
        return ApiResponse.ok(reportingService.getProductReport());
    }

    @GetMapping("/api/v1/reports/inventory")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','ACCOUNTANT')")
    public ApiResponse<InventoryReportResponse> inventory() {
        return ApiResponse.ok(reportingService.getInventoryReport());
    }

    @GetMapping({"/api/v1/reports/purchases", "/api/v1/reports/suppliers"})
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT')")
    public ApiResponse<List<PurchaseReportRow>> purchases() {
        return ApiResponse.ok(reportingService.getPurchaseAndSupplierReport());
    }

    @GetMapping("/api/v1/reports/payments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<List<PaymentReportRow>> payments() {
        return ApiResponse.ok(reportingService.getPaymentReport());
    }

    @GetMapping("/api/v1/reports/tax-gst")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<TaxGstReportResponse> taxGst(@RequestParam(required = false) UUID storeId) {
        return ApiResponse.ok(reportingService.getTaxGstReport(storeId));
    }

    @GetMapping("/api/v1/reports/pnl")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<PnlReportResponse> pnl(@RequestParam(required = false) UUID storeId) {
        return ApiResponse.ok(reportingService.getPnlReport(storeId));
    }

    @GetMapping("/api/v1/reports/stores/compare")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<List<StoreCompareRow>> compareStores() {
        return ApiResponse.ok(reportingService.compareStores());
    }

    @GetMapping("/api/v1/reports/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','ACCOUNTANT')")
    public ResponseEntity<byte[]> export(
            @RequestParam(defaultValue = "XLSX") String format,
            @RequestParam(required = false) UUID storeId
    ) {
        byte[] bytes = reportingService.exportReport(format, storeId);
        if ("PDF".equalsIgnoreCase(format)) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=storesphere-report.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(bytes);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=storesphere-report.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @PostMapping("/internal/v1/reports/ingest")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<Void> ingestSale(@RequestBody IngestSaleProjectionRequest request) {
        reportingService.ingestSale(request);
        return ApiResponse.accepted("Projection updated.");
    }
}
