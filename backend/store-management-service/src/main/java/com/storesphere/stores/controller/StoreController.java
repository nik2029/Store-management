package com.storesphere.stores.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.stores.dto.StoreDtos.*;
import com.storesphere.stores.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/stores")
public class StoreController {

    private final StoreService storeService;

    public StoreController(StoreService storeService) {
        this.storeService = storeService;
    }

    @GetMapping
    public PagedResponse<StoreResponse> listStores(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(storeService.listStores(page, size, sort));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER')")
    public ApiResponse<StoreResponse> createStore(@Valid @RequestBody CreateStoreRequest request) {
        return ApiResponse.ok(storeService.createStore(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<StoreResponse> getStore(@PathVariable UUID id) {
        return ApiResponse.ok(storeService.getStore(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<StoreResponse> updateStore(@PathVariable UUID id, @Valid @RequestBody UpdateStoreRequest request) {
        return ApiResponse.ok(storeService.updateStore(id, request));
    }

    @PostMapping("/{id}/open")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<StoreResponse> openStore(@PathVariable UUID id) {
        return ApiResponse.ok(storeService.setOpenStatus(id, true));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<StoreResponse> closeStore(@PathVariable UUID id) {
        return ApiResponse.ok(storeService.setOpenStatus(id, false));
    }

    @PutMapping("/{id}/hours")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<StoreResponse> updateHours(@PathVariable UUID id, @Valid @RequestBody List<OperatingHourDto> hours) {
        return ApiResponse.ok(storeService.updateHours(id, hours));
    }

    @PutMapping("/{id}/tax-config")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<StoreResponse> updateTaxConfig(@PathVariable UUID id, @Valid @RequestBody TaxConfigRequest request) {
        return ApiResponse.ok(storeService.updateTaxConfig(id, request));
    }

    @GetMapping("/{id}/activity")
    public PagedResponse<StoreActivityResponse> activity(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return PagedResponse.from(storeService.getActivity(id, page, size));
    }
}
