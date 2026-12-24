package com.storesphere.purchases.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.purchases.dto.PurchaseDtos.*;
import com.storesphere.purchases.service.PurchaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/purchases")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping({"/orders", "/history"})
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER','ACCOUNTANT','SUPPLIER')")
    public PagedResponse<PurchaseOrderResponse> listOrders(
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(purchaseService.listOrders(supplierId, page, size, sort));
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER','ACCOUNTANT','SUPPLIER')")
    public ApiResponse<PurchaseOrderResponse> getOrder(@PathVariable UUID id) {
        return ApiResponse.ok(purchaseService.getOrder(id));
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<PurchaseOrderResponse> createOrder(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        return ApiResponse.ok(purchaseService.createOrder(request));
    }

    @PostMapping("/orders/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<PurchaseOrderResponse> approveOrder(@PathVariable UUID id) {
        return ApiResponse.ok(purchaseService.approveOrder(id));
    }

    @PostMapping("/orders/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<PurchaseOrderResponse> rejectOrder(
            @PathVariable UUID id,
            @Valid @RequestBody RejectPurchaseOrderRequest request
    ) {
        return ApiResponse.ok(purchaseService.rejectOrder(id, request));
    }

    @PostMapping("/orders/{id}/grn")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public ApiResponse<GrnResponse> receiveGoods(
            @PathVariable UUID id,
            @Valid @RequestBody CreateGrnRequest request
    ) {
        return ApiResponse.ok(purchaseService.receiveGoods(id, request));
    }

    @PostMapping("/returns")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<PurchaseReturnResponse> createReturn(@Valid @RequestBody CreatePurchaseReturnRequest request) {
        return ApiResponse.ok(purchaseService.createReturn(request));
    }
}
