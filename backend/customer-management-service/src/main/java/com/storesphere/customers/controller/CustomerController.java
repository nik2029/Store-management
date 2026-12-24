package com.storesphere.customers.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.customers.dto.CustomerDtos.*;
import com.storesphere.customers.entity.CustomerFeedbackEntity;
import com.storesphere.customers.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER','SALES_EXECUTIVE','ACCOUNTANT')")
    public PagedResponse<CustomerResponse> listCustomers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(customerService.listCustomers(page, size, sort));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER','SALES_EXECUTIVE','CUSTOMER')")
    public ApiResponse<CustomerResponse> createCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        return ApiResponse.ok(customerService.createCustomer(request));
    }

    @GetMapping("/segments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','SALES_EXECUTIVE','ACCOUNTANT')")
    public ApiResponse<List<SegmentSummary>> segments() {
        return ApiResponse.ok(customerService.getSegments());
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerResponse> getCustomer(@PathVariable UUID id) {
        return ApiResponse.ok(customerService.getCustomer(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<CustomerResponse> updateCustomer(@PathVariable UUID id, @Valid @RequestBody UpdateCustomerRequest request) {
        return ApiResponse.ok(customerService.updateCustomer(id, request));
    }

    @GetMapping("/{id}/addresses")
    public ApiResponse<List<AddressResponse>> listAddresses(@PathVariable UUID id) {
        return ApiResponse.ok(customerService.listAddresses(id));
    }

    @PostMapping("/{id}/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AddressResponse> addAddress(@PathVariable UUID id, @Valid @RequestBody AddAddressRequest request) {
        return ApiResponse.ok(customerService.addAddress(id, request));
    }

    @DeleteMapping("/{id}/addresses/{addressId}")
    public ApiResponse<Void> deleteAddress(@PathVariable UUID id, @PathVariable UUID addressId) {
        customerService.deleteAddress(id, addressId);
        return ApiResponse.accepted("Address deleted.");
    }

    @GetMapping("/{id}/loyalty")
    public ApiResponse<LoyaltySummaryResponse> loyalty(@PathVariable UUID id) {
        return ApiResponse.ok(customerService.getLoyalty(id));
    }

    @PostMapping("/{id}/loyalty/earn")
    public ApiResponse<LoyaltySummaryResponse> earn(@PathVariable UUID id, @Valid @RequestBody LoyaltyPointsRequest request) {
        return ApiResponse.ok(customerService.earnPoints(id, request));
    }

    @PostMapping("/{id}/loyalty/redeem")
    public ApiResponse<LoyaltySummaryResponse> redeem(@PathVariable UUID id, @Valid @RequestBody LoyaltyPointsRequest request) {
        return ApiResponse.ok(customerService.redeemPoints(id, request));
    }

    @PostMapping("/{id}/store-credit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER','CASHIER')")
    public ApiResponse<CustomerResponse> adjustStoreCredit(@PathVariable UUID id, @Valid @RequestBody StoreCreditRequest request) {
        return ApiResponse.ok(customerService.adjustStoreCredit(id, request));
    }

    @GetMapping("/{id}/orders")
    public ApiResponse<List<CustomerOrderSummary>> orders(@PathVariable UUID id) {
        return ApiResponse.ok(customerService.getCustomerOrders(id));
    }

    @PostMapping("/{id}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerFeedbackEntity> feedback(@PathVariable UUID id, @Valid @RequestBody FeedbackRequest request) {
        return ApiResponse.ok(customerService.submitFeedback(id, request));
    }
}
