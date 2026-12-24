package com.storesphere.suppliers.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.suppliers.dto.SupplierDtos.*;
import com.storesphere.suppliers.service.SupplierService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping("/api/v1/suppliers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','ACCOUNTANT','SUPPLIER')")
    public PagedResponse<SupplierResponse> listSuppliers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(supplierService.listSuppliers(page, size, sort));
    }

    @PostMapping("/api/v1/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<SupplierResponse> createSupplier(@Valid @RequestBody CreateSupplierRequest request) {
        return ApiResponse.ok(supplierService.createSupplier(request));
    }

    @GetMapping("/api/v1/suppliers/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','ACCOUNTANT','SUPPLIER')")
    public ApiResponse<SupplierResponse> getSupplier(@PathVariable UUID id) {
        return ApiResponse.ok(supplierService.getSupplier(id));
    }

    @PutMapping("/api/v1/suppliers/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<SupplierResponse> updateSupplier(@PathVariable UUID id, @Valid @RequestBody UpdateSupplierRequest request) {
        return ApiResponse.ok(supplierService.updateSupplier(id, request));
    }

    @DeleteMapping("/api/v1/suppliers/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN')")
    public ApiResponse<Void> deleteSupplier(@PathVariable UUID id) {
        supplierService.softDeleteSupplier(id);
        return ApiResponse.accepted("Supplier archived.");
    }

    @GetMapping("/api/v1/suppliers/{id}/catalog")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','SUPPLIER')")
    public ApiResponse<List<SupplierCatalogItemResponse>> listCatalog(@PathVariable UUID id) {
        return ApiResponse.ok(supplierService.listCatalog(id));
    }

    @PostMapping("/api/v1/suppliers/{id}/catalog")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER','SUPPLIER')")
    public ApiResponse<SupplierCatalogItemResponse> addCatalogItem(
            @PathVariable UUID id,
            @Valid @RequestBody AddSupplierCatalogItemRequest request
    ) {
        return ApiResponse.ok(supplierService.addCatalogItem(id, request));
    }

    @PostMapping({"/api/v1/suppliers/{id}/ledger/payable", "/internal/v1/suppliers/{id}/ledger/payable"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LedgerEntryResponse> recordPayable(
            @PathVariable UUID id,
            @Valid @RequestBody RecordPayableRequest request
    ) {
        return ApiResponse.ok(supplierService.recordPayable(id, request));
    }

    @PostMapping("/api/v1/suppliers/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<SupplierPaymentResponse> recordPayment(
            @PathVariable UUID id,
            @Valid @RequestBody RecordSupplierPaymentRequest request
    ) {
        return ApiResponse.ok(supplierService.recordPayment(id, request));
    }

    @GetMapping("/api/v1/suppliers/{id}/ledger")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT','SUPPLIER')")
    public ApiResponse<List<LedgerEntryResponse>> getLedger(@PathVariable UUID id) {
        return ApiResponse.ok(supplierService.getLedger(id));
    }

    @GetMapping("/api/v1/suppliers/{id}/performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<SupplierPerformanceResponse> getPerformance(@PathVariable UUID id) {
        return ApiResponse.ok(supplierService.getPerformance(id));
    }
}
