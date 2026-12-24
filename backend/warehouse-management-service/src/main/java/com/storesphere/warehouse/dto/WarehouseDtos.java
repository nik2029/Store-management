package com.storesphere.warehouse.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class WarehouseDtos {

    private WarehouseDtos() {}

    public record CreateWarehouseRequest(
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 180) String name,
            @NotBlank String city,
            @NotBlank @Size(min = 2, max = 2) String stateCode,
            @Min(1) int capacityUnits
    ) {}

    public record CreateBinRequest(
            @NotBlank String zone,
            @NotBlank String aisle,
            @NotBlank String binCode,
            @Min(1) int maxCapacity,
            String sku,
            @Min(0) int currentQty
    ) {}

    public record CreateAllocationRequest(
            @NotNull UUID targetStoreId,
            @NotBlank String sku,
            @Min(1) int quantity
    ) {}

    public record BinResponse(UUID id, String zone, String aisle, String binCode, int maxCapacity, int currentQty, String sku) {}

    public record AllocationResponse(UUID id, UUID warehouseId, UUID targetStoreId, String sku, int quantity, String status) {}

    public record WarehouseResponse(
            UUID id,
            String code,
            String name,
            String city,
            String stateCode,
            int capacityUnits,
            int occupiedUnits,
            boolean active,
            List<BinResponse> bins
    ) {}
}
