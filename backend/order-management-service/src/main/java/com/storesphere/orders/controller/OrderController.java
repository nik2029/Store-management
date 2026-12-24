package com.storesphere.orders.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.common.web.StoreSphereHeaders;
import com.storesphere.orders.dto.OrderDtos.*;
import com.storesphere.orders.service.OrderService;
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
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/api/v1/orders")
    public PagedResponse<OrderResponse> listOrders(
            @RequestParam(required = false) UUID storeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(orderService.listOrders(storeId, page, size, sort));
    }

    @PostMapping("/api/v1/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader(value = StoreSphereHeaders.IDEMPOTENCY_KEY, required = false) String idempotencyKey
    ) {
        return ApiResponse.ok(orderService.createOrder(request, idempotencyKey));
    }

    @GetMapping("/api/v1/orders/{id}")
    public ApiResponse<OrderResponse> getOrder(@PathVariable UUID id) {
        return ApiResponse.ok(orderService.getOrder(id));
    }

    @PostMapping("/api/v1/orders/{id}/transition")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER','SALES_EXECUTIVE')")
    public ApiResponse<OrderResponse> transitionOrder(
            @PathVariable UUID id,
            @Valid @RequestBody TransitionOrderRequest request
    ) {
        return ApiResponse.ok(orderService.transitionOrder(id, request));
    }

    @PostMapping("/api/v1/orders/{id}/cancel")
    public ApiResponse<OrderResponse> cancelOrder(
            @PathVariable UUID id,
            @RequestBody(required = false) CancelOrderRequest request
    ) {
        return ApiResponse.ok(orderService.cancelOrder(id, request));
    }

    @PostMapping("/api/v1/orders/{id}/partial-cancel")
    public ApiResponse<OrderResponse> partialCancel(
            @PathVariable UUID id,
            @Valid @RequestBody PartialCancelRequest request
    ) {
        return ApiResponse.ok(orderService.partialCancel(id, request));
    }

    @PostMapping("/api/v1/orders/{id}/return")
    public ApiResponse<OrderResponse> initiateReturn(
            @PathVariable UUID id,
            @Valid @RequestBody ReturnOrderRequest request
    ) {
        return ApiResponse.ok(orderService.initiateReturn(id, request));
    }

    @GetMapping("/api/v1/pos/registers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER')")
    public ApiResponse<List<PosRegisterResponse>> listRegisters(@RequestParam(required = false) UUID storeId) {
        return ApiResponse.ok(orderService.listRegisters(storeId));
    }

    @PostMapping("/api/v1/pos/registers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<PosRegisterResponse> createRegister(@Valid @RequestBody CreatePosRegisterRequest request) {
        return ApiResponse.ok(orderService.createRegister(request));
    }

    @PostMapping("/api/v1/pos/registers/{id}/shifts/open")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER')")
    public ApiResponse<PosShiftResponse> openShift(
            @PathVariable UUID id,
            @Valid @RequestBody OpenPosShiftRequest request
    ) {
        return ApiResponse.ok(orderService.openShift(id, request));
    }

    @PostMapping("/api/v1/pos/shifts/{id}/close")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER')")
    public ApiResponse<PosShiftResponse> closeShift(
            @PathVariable UUID id,
            @Valid @RequestBody ClosePosShiftRequest request
    ) {
        return ApiResponse.ok(orderService.closeShift(id, request));
    }

    @GetMapping("/api/v1/pos/shifts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER')")
    public ApiResponse<List<PosShiftResponse>> listShifts() {
        return ApiResponse.ok(orderService.listShifts());
    }

    @PostMapping("/api/v1/pos/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER')")
    public ApiResponse<OrderResponse> posCheckout(
            @Valid @RequestBody PosCheckoutRequest request,
            @RequestHeader(value = StoreSphereHeaders.IDEMPOTENCY_KEY, required = false) String idempotencyKey
    ) {
        return ApiResponse.ok(orderService.posCheckout(request, idempotencyKey));
    }
}
