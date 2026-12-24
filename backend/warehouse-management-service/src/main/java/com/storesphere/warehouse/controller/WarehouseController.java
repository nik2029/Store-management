package com.storesphere.warehouse.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.warehouse.dto.WarehouseDtos.*;
import com.storesphere.warehouse.service.WarehouseService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping
    public PagedResponse<WarehouseResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return PagedResponse.from(warehouseService.listWarehouses(page, size, sort));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<WarehouseResponse> create(@Valid @RequestBody CreateWarehouseRequest request) {
        return ApiResponse.ok(warehouseService.createWarehouse(request));
    }

    @GetMapping("/{id}/bins")
    public ApiResponse<List<BinResponse>> listBins(@PathVariable UUID id) {
        return ApiResponse.ok(warehouseService.listBins(id));
    }

    @PostMapping("/{id}/bins")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<BinResponse> addBin(@PathVariable UUID id, @Valid @RequestBody CreateBinRequest request) {
        return ApiResponse.ok(warehouseService.addBin(id, request));
    }

    @PostMapping("/{id}/allocations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public ApiResponse<AllocationResponse> allocate(
            @PathVariable UUID id,
            @Valid @RequestBody CreateAllocationRequest request
    ) {
        return ApiResponse.ok(warehouseService.allocateToStore(id, request));
    }
}
