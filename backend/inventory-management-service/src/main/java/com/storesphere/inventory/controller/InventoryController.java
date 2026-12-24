package com.storesphere.inventory.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.common.web.StoreSphereHeaders;
import com.storesphere.inventory.dto.InventoryDtos.*;
import com.storesphere.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/api/v1/inventory")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER','CASHIER','SALES_EXECUTIVE')")
    public PagedResponse<InventoryItemResponse> listInventory(
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(inventoryService.listInventory(locationId, q, page, size, sort));
    }

    @PostMapping("/api/v1/inventory/stock-in")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public ApiResponse<InventoryItemResponse> stockIn(@Valid @RequestBody StockInRequest request) {
        return ApiResponse.ok(inventoryService.stockIn(request));
    }

    @PostMapping("/api/v1/inventory/stock-out")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public ApiResponse<InventoryItemResponse> stockOut(@Valid @RequestBody StockOutRequest request) {
        return ApiResponse.ok(inventoryService.stockOut(request));
    }

    @PostMapping("/api/v1/inventory/adjust")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','INVENTORY_MANAGER','STORE_MANAGER')")
    public ApiResponse<InventoryItemResponse> adjust(@Valid @RequestBody StockAdjustRequest request) {
        return ApiResponse.ok(inventoryService.adjustStock(request));
    }

    @PostMapping({"/api/v1/inventory/reserve", "/internal/v1/inventory/reserve"})
    public ApiResponse<ReservationResponse> reserve(
            @Valid @RequestBody ReserveStockRequest request,
            @RequestHeader(value = StoreSphereHeaders.IDEMPOTENCY_KEY, required = false) String idempotencyKey
    ) {
        return ApiResponse.ok(inventoryService.reserveStock(request, idempotencyKey));
    }

    @PostMapping({"/api/v1/inventory/release", "/internal/v1/inventory/release"})
    public ApiResponse<ReservationResponse> release(@Valid @RequestBody OrderStockActionRequest request) {
        return ApiResponse.ok(inventoryService.releaseOrderReservations(request.orderId()));
    }

    @PostMapping({"/api/v1/inventory/commit", "/internal/v1/inventory/commit"})
    public ApiResponse<ReservationResponse> commit(@Valid @RequestBody OrderStockActionRequest request) {
        return ApiResponse.ok(inventoryService.commitOrderReservations(request.orderId()));
    }

    @PostMapping("/internal/v1/inventory/stock-in")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InventoryItemResponse> internalStockIn(@Valid @RequestBody StockInRequest request) {
        return ApiResponse.ok(inventoryService.stockIn(request));
    }

    @GetMapping("/api/v1/inventory/transfers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public PagedResponse<TransferResponse> listTransfers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return PagedResponse.from(inventoryService.listTransfers(page, size));
    }

    @PostMapping("/api/v1/inventory/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','INVENTORY_MANAGER','WAREHOUSE_MANAGER','STORE_MANAGER')")
    public ApiResponse<TransferResponse> createTransfer(@Valid @RequestBody CreateTransferRequest request) {
        return ApiResponse.ok(inventoryService.createTransfer(request));
    }

    @PostMapping("/api/v1/inventory/transfers/{id}/receive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','INVENTORY_MANAGER','WAREHOUSE_MANAGER','STORE_MANAGER')")
    public ApiResponse<TransferResponse> receiveTransfer(@PathVariable UUID id) {
        return ApiResponse.ok(inventoryService.receiveTransfer(id));
    }

    @PostMapping("/api/v1/inventory/reconcile")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','INVENTORY_MANAGER')")
    public ApiResponse<InventoryItemResponse> reconcile(@Valid @RequestBody ReconcileStockRequest request) {
        return ApiResponse.ok(inventoryService.reconcileStock(request));
    }

    @GetMapping("/api/v1/inventory/alerts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public ApiResponse<List<StockAlertResponse>> alerts() {
        return ApiResponse.ok(inventoryService.getAlerts());
    }

    @GetMapping("/api/v1/inventory/valuation")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','INVENTORY_MANAGER','ACCOUNTANT')")
    public ApiResponse<InventoryValuationResponse> valuation(@RequestParam(required = false) UUID locationId) {
        return ApiResponse.ok(inventoryService.getValuation(locationId));
    }

    @GetMapping("/api/v1/inventory/forecast")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','INVENTORY_MANAGER','STORE_MANAGER')")
    public ApiResponse<List<ForecastLine>> forecast(@RequestParam(required = false) UUID locationId) {
        return ApiResponse.ok(inventoryService.getForecast(locationId));
    }

    @GetMapping("/api/v1/inventory/movements")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public PagedResponse<StockMovementResponse> movements(
            @RequestParam(required = false) UUID locationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return PagedResponse.from(inventoryService.listMovements(locationId, page, size));
    }
}
