package com.storesphere.reporting.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ReportingDtos {

    private ReportingDtos() {}

    public record IngestSaleProjectionRequest(
            LocalDate reportDate,
            UUID storeId,
            String storeName,
            int ordersCount,
            BigDecimal grossSales,
            BigDecimal discountTotal,
            BigDecimal cgstTotal,
            BigDecimal sgstTotal,
            BigDecimal igstTotal,
            BigDecimal cogsTotal,
            String sku,
            String productName,
            BigDecimal unitsSold
    ) {}

    public record DashboardReportResponse(
            long totalOrders,
            BigDecimal grossSales,
            BigDecimal netRevenue,
            BigDecimal totalTaxCollected,
            BigDecimal inventoryValuation,
            long lowStockSkus,
            List<SalesDailyRow> dailyTrend
    ) {}

    public record SalesDailyRow(
            LocalDate reportDate,
            UUID storeId,
            String storeName,
            int ordersCount,
            BigDecimal grossSales,
            BigDecimal discountTotal,
            BigDecimal taxTotal,
            BigDecimal netRevenue
    ) {}

    public record ProductPerformanceRow(
            String sku,
            String productName,
            BigDecimal unitsSold,
            BigDecimal totalRevenue
    ) {}

    public record InventoryReportResponse(
            BigDecimal totalAvailableUnits,
            BigDecimal totalValuationAmount,
            long lowStockCount,
            List<InventorySnapshotRow> items
    ) {}

    public record InventorySnapshotRow(
            UUID locationId,
            String sku,
            BigDecimal availableQty,
            BigDecimal valuationAmount,
            boolean lowStock
    ) {}

    public record PurchaseReportRow(
            UUID supplierId,
            int poCount,
            BigDecimal totalSpend
    ) {}

    public record PaymentReportRow(
            String gateway,
            String method,
            int txCount,
            BigDecimal capturedAmount,
            BigDecimal refundedAmount
    ) {}

    public record TaxGstReportResponse(
            BigDecimal totalCgst,
            BigDecimal totalSgst,
            BigDecimal totalIgst,
            BigDecimal totalGstLiability,
            List<SalesDailyRow> breakdown
    ) {}

    public record PnlReportResponse(
            BigDecimal grossSales,
            BigDecimal discounts,
            BigDecimal taxCollected,
            BigDecimal netSalesExclTax,
            BigDecimal cogs,
            BigDecimal grossProfit,
            BigDecimal grossMarginPct
    ) {}

    public record StoreCompareRow(
            UUID storeId,
            String storeName,
            long totalOrders,
            BigDecimal grossSales,
            BigDecimal netRevenue
    ) {}
}
