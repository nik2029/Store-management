package com.storesphere.reporting.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.storesphere.common.exception.BadRequestException;
import com.storesphere.common.persistence.routing.ReadOnlyConnection;
import com.storesphere.reporting.dto.ReportingDtos.*;
import com.storesphere.reporting.entity.InventorySnapshotEntity;
import com.storesphere.reporting.entity.PaymentSummaryProjectionEntity;
import com.storesphere.reporting.entity.ProductSalesProjectionEntity;
import com.storesphere.reporting.entity.PurchaseSummaryProjectionEntity;
import com.storesphere.reporting.entity.SalesDailyProjectionEntity;
import com.storesphere.reporting.repository.InventorySnapshotRepository;
import com.storesphere.reporting.repository.PaymentSummaryProjectionRepository;
import com.storesphere.reporting.repository.ProductSalesProjectionRepository;
import com.storesphere.reporting.repository.PurchaseSummaryProjectionRepository;
import com.storesphere.reporting.repository.SalesDailyProjectionRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReportingService {

    private final SalesDailyProjectionRepository salesRepo;
    private final ProductSalesProjectionRepository productRepo;
    private final InventorySnapshotRepository inventoryRepo;
    private final PurchaseSummaryProjectionRepository purchaseRepo;
    private final PaymentSummaryProjectionRepository paymentRepo;

    public ReportingService(
            SalesDailyProjectionRepository salesRepo,
            ProductSalesProjectionRepository productRepo,
            InventorySnapshotRepository inventoryRepo,
            PurchaseSummaryProjectionRepository purchaseRepo,
            PaymentSummaryProjectionRepository paymentRepo
    ) {
        this.salesRepo = salesRepo;
        this.productRepo = productRepo;
        this.inventoryRepo = inventoryRepo;
        this.purchaseRepo = purchaseRepo;
        this.paymentRepo = paymentRepo;
    }

    @Transactional
    public void ingestSale(IngestSaleProjectionRequest req) {
        LocalDate date = req.reportDate() != null ? req.reportDate() : LocalDate.now();
        UUID storeId = req.storeId() != null ? req.storeId() : UUID.randomUUID();
        SalesDailyProjectionEntity daily = salesRepo.findByReportDateAndStoreId(date, storeId)
                .orElseGet(() -> {
                    SalesDailyProjectionEntity fresh = new SalesDailyProjectionEntity();
                    fresh.setReportDate(date);
                    fresh.setStoreId(storeId);
                    fresh.setStoreName(req.storeName() != null ? req.storeName() : "StoreSphere Store");
                    return fresh;
                });

        BigDecimal gross = nonNull(req.grossSales());
        BigDecimal disc = nonNull(req.discountTotal());
        BigDecimal cgst = nonNull(req.cgstTotal());
        BigDecimal sgst = nonNull(req.sgstTotal());
        BigDecimal igst = nonNull(req.igstTotal());
        BigDecimal tax = cgst.add(sgst).add(igst);
        BigDecimal cogs = nonNull(req.cogsTotal());
        BigDecimal net = gross.subtract(disc).max(BigDecimal.ZERO);

        daily.setOrdersCount(daily.getOrdersCount() + Math.max(1, req.ordersCount()));
        daily.setGrossSales(daily.getGrossSales().add(gross));
        daily.setDiscountTotal(daily.getDiscountTotal().add(disc));
        daily.setCgstTotal(daily.getCgstTotal().add(cgst));
        daily.setSgstTotal(daily.getSgstTotal().add(sgst));
        daily.setIgstTotal(daily.getIgstTotal().add(igst));
        daily.setTaxTotal(daily.getTaxTotal().add(tax));
        daily.setCogsTotal(daily.getCogsTotal().add(cogs));
        daily.setNetRevenue(daily.getNetRevenue().add(net));
        salesRepo.save(daily);

        if (req.sku() != null && !req.sku().isBlank()) {
            recordProductSale(req.sku(), req.productName() != null ? req.productName() : req.sku(),
                    req.unitsSold() != null ? req.unitsSold() : BigDecimal.ONE, net);
        }
    }

    @Transactional
    public void recordProductSale(String sku, String productName, BigDecimal qty, BigDecimal revenue) {
        String normalized = sku.trim().toUpperCase();
        ProductSalesProjectionEntity prod = productRepo.findBySkuIgnoreCase(normalized)
                .orElseGet(() -> {
                    ProductSalesProjectionEntity p = new ProductSalesProjectionEntity();
                    p.setSku(normalized);
                    p.setProductName(productName);
                    return p;
                });
        prod.setUnitsSold(prod.getUnitsSold().add(qty));
        prod.setTotalRevenue(prod.getTotalRevenue().add(revenue));
        productRepo.save(prod);
    }

    @Transactional
    public void recordInventorySnapshot(UUID locationId, String sku, BigDecimal availableQty, BigDecimal valuationAmount, boolean lowStock) {
        String normalized = sku.trim().toUpperCase();
        InventorySnapshotEntity snap = inventoryRepo.findByLocationIdAndSkuIgnoreCase(locationId, normalized)
                .orElseGet(() -> {
                    InventorySnapshotEntity s = new InventorySnapshotEntity();
                    s.setLocationId(locationId);
                    s.setSku(normalized);
                    return s;
                });
        snap.setAvailableQty(availableQty);
        snap.setValuationAmount(valuationAmount);
        snap.setLowStock(lowStock);
        inventoryRepo.save(snap);
    }

    @Transactional
    public void recordPurchaseSummary(UUID supplierId, BigDecimal amount) {
        PurchaseSummaryProjectionEntity sum = purchaseRepo.findBySupplierId(supplierId)
                .orElseGet(() -> {
                    PurchaseSummaryProjectionEntity p = new PurchaseSummaryProjectionEntity();
                    p.setSupplierId(supplierId);
                    return p;
                });
        sum.setPoCount(sum.getPoCount() + 1);
        sum.setTotalSpend(sum.getTotalSpend().add(amount));
        purchaseRepo.save(sum);
    }

    @Transactional
    public void recordPaymentSummary(String gateway, String method, BigDecimal captured, BigDecimal refunded) {
        PaymentSummaryProjectionEntity sum = paymentRepo.findByGatewayAndMethod(gateway, method)
                .orElseGet(() -> {
                    PaymentSummaryProjectionEntity p = new PaymentSummaryProjectionEntity();
                    p.setGateway(gateway);
                    p.setMethod(method);
                    return p;
                });
        sum.setTxCount(sum.getTxCount() + 1);
        sum.setCapturedAmount(sum.getCapturedAmount().add(nonNull(captured)));
        sum.setRefundedAmount(sum.getRefundedAmount().add(nonNull(refunded)));
        paymentRepo.save(sum);
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public DashboardReportResponse getDashboard(UUID storeId) {
        List<SalesDailyRow> rows = getSalesReport(storeId);
        long orders = rows.stream().mapToLong(SalesDailyRow::ordersCount).sum();
        BigDecimal gross = rows.stream().map(SalesDailyRow::grossSales).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = rows.stream().map(SalesDailyRow::netRevenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = rows.stream().map(SalesDailyRow::taxTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<InventorySnapshotEntity> snaps = inventoryRepo.findAll();
        BigDecimal invVal = snaps.stream().map(InventorySnapshotEntity::getValuationAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long lowStock = snaps.stream().filter(InventorySnapshotEntity::isLowStock).count();

        return new DashboardReportResponse(orders, gross, net, tax, invVal, lowStock, rows);
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public List<SalesDailyRow> getSalesReport(UUID storeId) {
        List<SalesDailyProjectionEntity> list = storeId != null
                ? salesRepo.findAllByStoreIdOrderByReportDateDesc(storeId)
                : salesRepo.findAllByOrderByReportDateDesc();
        return list.stream()
                .map(s -> new SalesDailyRow(
                        s.getReportDate(), s.getStoreId(), s.getStoreName(), s.getOrdersCount(),
                        s.getGrossSales(), s.getDiscountTotal(), s.getTaxTotal(), s.getNetRevenue()
                ))
                .toList();
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public List<ProductPerformanceRow> getProductReport() {
        return productRepo.findAllByOrderByTotalRevenueDesc().stream()
                .map(p -> new ProductPerformanceRow(p.getSku(), p.getProductName(), p.getUnitsSold(), p.getTotalRevenue()))
                .toList();
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public InventoryReportResponse getInventoryReport() {
        List<InventorySnapshotEntity> list = inventoryRepo.findAll();
        BigDecimal units = list.stream().map(InventorySnapshotEntity::getAvailableQty).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal val = list.stream().map(InventorySnapshotEntity::getValuationAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long low = list.stream().filter(InventorySnapshotEntity::isLowStock).count();
        List<InventorySnapshotRow> rows = list.stream()
                .map(s -> new InventorySnapshotRow(s.getLocationId(), s.getSku(), s.getAvailableQty(), s.getValuationAmount(), s.isLowStock()))
                .toList();
        return new InventoryReportResponse(units, val, low, rows);
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public List<PurchaseReportRow> getPurchaseAndSupplierReport() {
        return purchaseRepo.findAll().stream()
                .map(p -> new PurchaseReportRow(p.getSupplierId(), p.getPoCount(), p.getTotalSpend()))
                .toList();
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public List<PaymentReportRow> getPaymentReport() {
        return paymentRepo.findAll().stream()
                .map(p -> new PaymentReportRow(p.getGateway(), p.getMethod(), p.getTxCount(), p.getCapturedAmount(), p.getRefundedAmount()))
                .toList();
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public TaxGstReportResponse getTaxGstReport(UUID storeId) {
        List<SalesDailyProjectionEntity> list = storeId != null
                ? salesRepo.findAllByStoreIdOrderByReportDateDesc(storeId)
                : salesRepo.findAllByOrderByReportDateDesc();

        BigDecimal cgst = list.stream().map(SalesDailyProjectionEntity::getCgstTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal sgst = list.stream().map(SalesDailyProjectionEntity::getSgstTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal igst = list.stream().map(SalesDailyProjectionEntity::getIgstTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TaxGstReportResponse(cgst, sgst, igst, cgst.add(sgst).add(igst), getSalesReport(storeId));
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public PnlReportResponse getPnlReport(UUID storeId) {
        List<SalesDailyProjectionEntity> list = storeId != null
                ? salesRepo.findAllByStoreIdOrderByReportDateDesc(storeId)
                : salesRepo.findAllByOrderByReportDateDesc();

        BigDecimal gross = list.stream().map(SalesDailyProjectionEntity::getGrossSales).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal disc = list.stream().map(SalesDailyProjectionEntity::getDiscountTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = list.stream().map(SalesDailyProjectionEntity::getTaxTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cogs = list.stream().map(SalesDailyProjectionEntity::getCogsTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netExclTax = gross.subtract(disc).subtract(tax).max(BigDecimal.ZERO);
        BigDecimal grossProfit = netExclTax.subtract(cogs);
        BigDecimal marginPct = netExclTax.compareTo(BigDecimal.ZERO) > 0
                ? grossProfit.multiply(BigDecimal.valueOf(100)).divide(netExclTax, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return new PnlReportResponse(gross, disc, tax, netExclTax, cogs, grossProfit, marginPct);
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public List<StoreCompareRow> compareStores() {
        Map<UUID, List<SalesDailyProjectionEntity>> byStore = salesRepo.findAll().stream()
                .collect(Collectors.groupingBy(SalesDailyProjectionEntity::getStoreId));
        return byStore.entrySet().stream()
                .map(e -> new StoreCompareRow(
                        e.getKey(),
                        e.getValue().get(0).getStoreName(),
                        e.getValue().stream().mapToLong(SalesDailyProjectionEntity::getOrdersCount).sum(),
                        e.getValue().stream().map(SalesDailyProjectionEntity::getGrossSales).reduce(BigDecimal.ZERO, BigDecimal::add),
                        e.getValue().stream().map(SalesDailyProjectionEntity::getNetRevenue).reduce(BigDecimal.ZERO, BigDecimal::add)
                ))
                .toList();
    }

    @ReadOnlyConnection
    @Transactional(readOnly = true)
    public byte[] exportReport(String format, UUID storeId) {
        List<SalesDailyRow> rows = getSalesReport(storeId);
        if ("PDF".equalsIgnoreCase(format)) {
            return exportPdf(rows);
        }
        return exportXlsx(rows);
    }

    private byte[] exportXlsx(List<SalesDailyRow> rows) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Sales Report");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Date");
            header.createCell(1).setCellValue("Store");
            header.createCell(2).setCellValue("Orders");
            header.createCell(3).setCellValue("Gross Sales");
            header.createCell(4).setCellValue("Discounts");
            header.createCell(5).setCellValue("Tax");
            header.createCell(6).setCellValue("Net Revenue");

            int idx = 1;
            for (SalesDailyRow r : rows) {
                Row row = sheet.createRow(idx++);
                row.createCell(0).setCellValue(r.reportDate().toString());
                row.createCell(1).setCellValue(r.storeName());
                row.createCell(2).setCellValue(r.ordersCount());
                row.createCell(3).setCellValue(r.grossSales().doubleValue());
                row.createCell(4).setCellValue(r.discountTotal().doubleValue());
                row.createCell(5).setCellValue(r.taxTotal().doubleValue());
                row.createCell(6).setCellValue(r.netRevenue().doubleValue());
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BadRequestException("XLSX_EXPORT_FAILED", "Could not generate XLSX report.");
        }
    }

    private byte[] exportPdf(List<SalesDailyRow> rows) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(40, 25, 85));
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

            doc.add(new Paragraph("STORESPHERE EXECUTIVE ANALYTICS REPORT", titleFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            for (String h : List.of("Date", "Store", "Orders", "Gross Sales", "Tax", "Net Revenue")) {
                PdfPCell c = new PdfPCell(new Phrase(h, headFont));
                c.setBackgroundColor(new Color(238, 235, 250));
                table.addCell(c);
            }
            for (SalesDailyRow r : rows) {
                table.addCell(new Phrase(r.reportDate().toString(), bodyFont));
                table.addCell(new Phrase(r.storeName(), bodyFont));
                table.addCell(new Phrase(String.valueOf(r.ordersCount()), bodyFont));
                table.addCell(new Phrase(r.grossSales().toPlainString(), bodyFont));
                table.addCell(new Phrase(r.taxTotal().toPlainString(), bodyFont));
                table.addCell(new Phrase(r.netRevenue().toPlainString(), bodyFont));
            }
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BadRequestException("PDF_EXPORT_FAILED", "Could not generate PDF report.");
        }
    }

    private BigDecimal nonNull(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
