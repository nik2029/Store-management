package com.storesphere.stores.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class StoreDtos {

    private StoreDtos() {}

    public record CreateStoreRequest(
            @NotNull UUID organizationId,
            @NotBlank @Size(max = 40) String storeCode,
            @NotBlank @Size(max = 180) String name,
            @NotBlank String city,
            @NotBlank String state,
            @NotBlank @Size(min = 2, max = 2) String stateCode,
            @NotBlank @Size(min = 15, max = 15) String gstin,
            String phone,
            boolean allowNegativeStock,
            @DecimalMin("0.00") @DecimalMax("28.00") BigDecimal defaultTaxRate
    ) {}

    public record UpdateStoreRequest(
            String name,
            String phone,
            Boolean allowNegativeStock
    ) {}

    public record TaxConfigRequest(
            @NotNull @DecimalMin("0.00") @DecimalMax("28.00") BigDecimal defaultTaxRate,
            @NotBlank @Size(min = 15, max = 15) String gstin,
            @NotBlank @Size(min = 2, max = 2) String stateCode
    ) {}

    public record OperatingHourDto(
            int dayOfWeek,
            LocalTime openTime,
            LocalTime closeTime,
            boolean closed
    ) {}

    public record StoreResponse(
            UUID id,
            UUID organizationId,
            String storeCode,
            String name,
            String city,
            String state,
            String stateCode,
            String gstin,
            String phone,
            boolean open,
            boolean allowNegativeStock,
            BigDecimal defaultTaxRate,
            List<OperatingHourDto> operatingHours
    ) {}

    public record StoreActivityResponse(
            UUID id,
            String activityType,
            String description,
            UUID actorId,
            Instant createdAt
    ) {}
}
