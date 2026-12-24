package com.storesphere.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class InventoryDtos {

    private InventoryDtos() {}

    public record StockInRequest(
            @NotNull UUID locationId,
            String locationType,
            UUID variantId,
            @NotBlank String sku,
            String productName,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotNull @DecimalMin("0.0000") BigDecimal unitCost,
            Integer reorderPoint,
            Boolean allowNegativeStock,
            String batchNumber,
            String serialNumber,
            LocalDate manufacturedDate,
            LocalDate expiryDate,
            String referenceType,
            UUID referenceId,
            String notes
    ) {}

    public record StockOutRequest(
            @NotNull UUID locationId,
            UUID variantId,
            @NotBlank String sku,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            String referenceType,
            UUID referenceId,
            String notes
    ) {}

    public record StockAdjustRequest(
            @NotNull UUID locationId,
            @NotBlank String sku,
            @NotNull BigDecimal deltaQty,
            String notes
    ) {}

    public record ReservationItemRequest(
            UUID variantId,
            String sku,
            @NotNull @DecimalMin("0.001") BigDecimal quantity
    ) {}

    public record ReserveStockRequest(
            @NotNull UUID locationId,
            @NotNull UUID orderId,
            String idempotencyKey,
            @NotEmpty @Valid List<ReservationItemRequest> items
    ) {}

    public record OrderStockActionRequest(
            @NotNull UUID orderId
    ) {}

    public record CreateTransferRequest(
            @NotNull UUID fromLocationId,
            String fromLocationType,
            @NotNull UUID toLocationId,
            String toLocationType,
            UUID variantId,
            @NotBlank String sku,
            @NotNull @DecimalMin("0.001") BigDecimal quantity
    ) {}

    public record ReconcileStockRequest(
            @NotNull UUID locationId,
            @NotBlank String sku,
            @NotNull @DecimalMin("0.000") BigDecimal physicalCount,
            String notes
    ) {}

    public record InventoryItemResponse(
            UUID id,
            UUID locationId,
            String locationType,
            UUID variantId,
            String sku,
            String productName,
            BigDecimal onHandQty,
            BigDecimal reservedQty,
            BigDecimal availableQty,
            BigDecimal avgUnitCost,
            int reorderPoint,
            boolean allowNegativeStock
    ) {}

    public record ReservationResponse(
            UUID orderId,
            String idempotencyKey,
            String status,
            Instant expiresAt,
            int lineCount
    ) {}

    public record StockMovementResponse(
            UUID id,
            UUID locationId,
            String sku,
            String movementType,
            BigDecimal deltaQty,
            BigDecimal balanceAfter,
            BigDecimal unitCost,
            String referenceType,
            UUID referenceId,
            String notes,
            UUID actorId,
            Instant createdAt
    ) {}

    public record TransferResponse(
            UUID id,
            String transferNumber,
            UUID fromLocationId,
            UUID toLocationId,
            String sku,
            BigDecimal quantity,
            BigDecimal unitCost,
            String status,
            Instant dispatchedAt,
            Instant receivedAt
    ) {}

    public record StockAlertResponse(
            UUID inventoryItemId,
            UUID locationId,
            String sku,
            String productName,
            BigDecimal availableQty,
            int reorderPoint,
            String severity
    ) {}

    public record ValuationLine(
            UUID locationId,
            String sku,
            String productName,
            BigDecimal onHandQty,
            BigDecimal avgUnitCost,
            BigDecimal totalValue
    ) {}

    public record InventoryValuationResponse(
            BigDecimal totalInventoryValue,
            BigDecimal totalUnitsOnHand,
            List<ValuationLine> items
    ) {}

    public record ForecastLine(
            UUID locationId,
            String sku,
            String productName,
            BigDecimal availableQty,
            BigDecimal avgDailyConsumption,
            BigDecimal estimatedDaysOfSupply,
            BigDecimal recommendedReorderQty
    ) {}
}
