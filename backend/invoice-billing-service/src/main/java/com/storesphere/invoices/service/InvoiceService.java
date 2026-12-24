package com.storesphere.invoices.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.BadRequestException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.invoices.dto.InvoiceDtos.*;
import com.storesphere.invoices.entity.CreditDebitNoteEntity;
import com.storesphere.invoices.entity.GstTaxRuleEntity;
import com.storesphere.invoices.entity.InvoiceEntity;
import com.storesphere.invoices.entity.InvoiceLineEntity;
import com.storesphere.invoices.entity.InvoiceSequenceEntity;
import com.storesphere.invoices.repository.CreditDebitNoteRepository;
import com.storesphere.invoices.repository.GstTaxRuleRepository;
import com.storesphere.invoices.repository.InvoiceLineRepository;
import com.storesphere.invoices.repository.InvoiceRepository;
import com.storesphere.invoices.repository.InvoiceSequenceRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceService.class);
    private static final Set<String> ALLOWED_SORTS = Set.of("issuedAt", "invoiceNumber", "grandTotal");

    private final InvoiceRepository invoiceRepository;
    private final InvoiceLineRepository lineRepository;
    private final CreditDebitNoteRepository noteRepository;
    private final GstTaxRuleRepository taxRuleRepository;
    private final InvoiceSequenceRepository sequenceRepository;
    private final S3Client s3Client;
    private final JavaMailSender mailSender;

    @Value("${storesphere.s3.bucket-invoices:storesphere-invoices}")
    private String invoicesBucket;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            InvoiceLineRepository lineRepository,
            CreditDebitNoteRepository noteRepository,
            GstTaxRuleRepository taxRuleRepository,
            InvoiceSequenceRepository sequenceRepository,
            ObjectProvider<S3Client> s3Provider,
            ObjectProvider<JavaMailSender> mailProvider
    ) {
        this.invoiceRepository = invoiceRepository;
        this.lineRepository = lineRepository;
        this.noteRepository = noteRepository;
        this.taxRuleRepository = taxRuleRepository;
        this.sequenceRepository = sequenceRepository;
        this.s3Client = s3Provider.getIfAvailable();
        this.mailSender = mailProvider.getIfAvailable();
    }

    @PostConstruct
    @Transactional
    public void seedDefaultTaxRules() {
        seedRule("7318", "Screws, bolts, nuts and industrial fasteners", new BigDecimal("18.00"));
        seedRule("8467", "Hand-held power tools and drills", new BigDecimal("18.00"));
        seedRule("2523", "Portland cement and construction binders", new BigDecimal("28.00"));
        seedRule("8504", "Electrical transformers and power supplies", new BigDecimal("18.00"));
    }

    private void seedRule(String hsn, String desc, BigDecimal rate) {
        if (taxRuleRepository.findByHsnCode(hsn).isEmpty()) {
            GstTaxRuleEntity rule = new GstTaxRuleEntity();
            rule.setHsnCode(hsn);
            rule.setDescription(desc);
            rule.setGstRate(rate);
            taxRuleRepository.save(rule);
        }
    }

    @Transactional(readOnly = true)
    public Page<InvoiceResponse> listInvoices(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("issuedAt").descending());
        return invoiceRepository.findAllByOrderByIssuedAtDesc(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(UUID id) {
        return toResponse(findInvoice(id));
    }

    @Transactional
    public InvoiceResponse generateInvoice(CreateInvoiceRequest req) {
        var existing = invoiceRepository.findByOrderId(req.orderId());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        String storeState = req.storeStateCode().trim().toUpperCase();
        String custState = req.customerStateCode().trim().toUpperCase();
        boolean intraState = storeState.equals(custState);
        String supplyType = intraState ? "INTRA_STATE" : "INTER_STATE";

        String invoiceNumber = nextInvoiceNumber();

        InvoiceEntity invoice = new InvoiceEntity();
        invoice.setInvoiceNumber(invoiceNumber);
        invoice.setOrderId(req.orderId());
        invoice.setOrderNumber(req.orderNumber());
        invoice.setStoreId(req.storeId());
        invoice.setStoreName(req.storeName() != null ? req.storeName() : "StoreSphere Store");
        invoice.setStoreGstin(req.storeGstin().trim().toUpperCase());
        invoice.setStoreStateCode(storeState);
        invoice.setCustomerId(req.customerId());
        invoice.setCustomerName(req.customerName().trim());
        invoice.setCustomerEmail(req.customerEmail());
        invoice.setCustomerGstin(req.customerGstin());
        invoice.setCustomerStateCode(custState);
        invoice.setSupplyType(supplyType);
        invoice.setDiscountTotal(req.discountTotal() != null ? req.discountTotal() : BigDecimal.ZERO);
        invoice.setTaxableValue(BigDecimal.ZERO);
        invoice.setGrandTotal(BigDecimal.ZERO);
        invoice.setIssuedAt(Instant.now());
        invoice = invoiceRepository.save(invoice);

        BigDecimal totalTaxable = BigDecimal.ZERO;
        BigDecimal totalCgst = BigDecimal.ZERO;
        BigDecimal totalSgst = BigDecimal.ZERO;
        BigDecimal totalIgst = BigDecimal.ZERO;

        for (InvoiceLineRequest lr : req.items()) {
            BigDecimal gross = lr.quantity().multiply(lr.unitPrice()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal rate = lr.gstRate();
            BigDecimal taxable;
            BigDecimal tax;

            if (lr.taxInclusive()) {
                BigDecimal divisor = BigDecimal.ONE.add(rate.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
                taxable = gross.divide(divisor, 2, RoundingMode.HALF_UP);
                tax = gross.subtract(taxable);
            } else {
                taxable = gross;
                tax = taxable.multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            }

            BigDecimal cgst = intraState ? tax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            BigDecimal sgst = intraState ? tax.subtract(cgst) : BigDecimal.ZERO;
            BigDecimal igst = intraState ? BigDecimal.ZERO : tax;
            BigDecimal lineTotal = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);

            InvoiceLineEntity line = new InvoiceLineEntity();
            line.setInvoiceId(invoice.getId());
            line.setSku(lr.sku().trim().toUpperCase());
            line.setProductName(lr.productName().trim());
            line.setHsnCode(lr.hsnCode() != null && !lr.hsnCode().isBlank() ? lr.hsnCode().trim() : "9999");
            line.setQuantity(lr.quantity());
            line.setUnitPrice(lr.unitPrice());
            line.setTaxInclusive(lr.taxInclusive());
            line.setGstRate(rate);
            line.setTaxableValue(taxable);
            line.setCgstAmount(cgst);
            line.setSgstAmount(sgst);
            line.setIgstAmount(igst);
            line.setLineTotal(lineTotal);
            lineRepository.save(line);

            totalTaxable = totalTaxable.add(taxable);
            totalCgst = totalCgst.add(cgst);
            totalSgst = totalSgst.add(sgst);
            totalIgst = totalIgst.add(igst);
        }

        BigDecimal grandTotal = totalTaxable.add(totalCgst).add(totalSgst).add(totalIgst)
                .subtract(invoice.getDiscountTotal())
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        invoice.setTaxableValue(totalTaxable.setScale(2, RoundingMode.HALF_UP));
        invoice.setCgstTotal(totalCgst.setScale(2, RoundingMode.HALF_UP));
        invoice.setSgstTotal(totalSgst.setScale(2, RoundingMode.HALF_UP));
        invoice.setIgstTotal(totalIgst.setScale(2, RoundingMode.HALF_UP));
        invoice.setGrandTotal(grandTotal);
        invoice.setPdfS3Key("invoices/" + invoiceNumber + ".pdf");
        invoice = invoiceRepository.save(invoice);

        if (s3Client != null) {
            try {
                byte[] pdfBytes = renderInvoicePdf(invoice.getId());
                s3Client.putObject(
                        PutObjectRequest.builder()
                                .bucket(invoicesBucket)
                                .key(invoice.getPdfS3Key())
                                .contentType("application/pdf")
                                .build(),
                        RequestBody.fromBytes(pdfBytes)
                );
            } catch (Exception ex) {
                log.warn("S3 upload skipped for invoice {}: {}", invoiceNumber, ex.getMessage());
            }
        }
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public byte[] renderInvoicePdf(UUID invoiceId) {
        InvoiceEntity inv = findInvoice(invoiceId);
        List<InvoiceLineEntity> lines = lineRepository.findAllByInvoiceId(invoiceId);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(40, 25, 85));
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

            doc.add(new Paragraph("STORESPHERE TAX INVOICE", titleFont));
            doc.add(new Paragraph("Invoice Number: " + inv.getInvoiceNumber() + "   |   Order: " + inv.getOrderNumber(), headerFont));
            doc.add(new Paragraph("Seller: " + inv.getStoreName() + " (GSTIN: " + inv.getStoreGstin() + ", State: " + inv.getStoreStateCode() + ")", bodyFont));
            doc.add(new Paragraph("Buyer: " + inv.getCustomerName()
                    + (inv.getCustomerGstin() != null ? " (GSTIN: " + inv.getCustomerGstin() + ")" : "")
                    + " | State: " + inv.getCustomerStateCode() + " | Supply: " + inv.getSupplyType(), bodyFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(7);
            table.setWidthPercentage(100);
            for (String h : List.of("SKU / Item", "HSN", "Qty", "Taxable", "CGST", "SGST/IGST", "Total")) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
                cell.setBackgroundColor(new Color(238, 235, 250));
                table.addCell(cell);
            }
            for (InvoiceLineEntity l : lines) {
                table.addCell(new Phrase(l.getSku() + " - " + l.getProductName(), bodyFont));
                table.addCell(new Phrase(l.getHsnCode(), bodyFont));
                table.addCell(new Phrase(l.getQuantity().toPlainString(), bodyFont));
                table.addCell(new Phrase(l.getTaxableValue().toPlainString(), bodyFont));
                table.addCell(new Phrase(l.getCgstAmount().toPlainString(), bodyFont));
                BigDecimal sgstOrIgst = "INTRA_STATE".equals(inv.getSupplyType()) ? l.getSgstAmount() : l.getIgstAmount();
                table.addCell(new Phrase(sgstOrIgst.toPlainString(), bodyFont));
                table.addCell(new Phrase(l.getLineTotal().toPlainString(), bodyFont));
            }
            doc.add(table);
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph(
                    "Taxable: INR " + inv.getTaxableValue()
                            + " | CGST: INR " + inv.getCgstTotal()
                            + " | SGST: INR " + inv.getSgstTotal()
                            + " | IGST: INR " + inv.getIgstTotal(),
                    bodyFont
            ));
            doc.add(new Paragraph("GRAND TOTAL: INR " + inv.getGrandTotal(), headerFont));

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BadRequestException("PDF_GENERATION_FAILED", "Failed to render GST PDF invoice.");
        }
    }

    @Transactional
    public NoteResponse issueNote(UUID invoiceId, String noteType, CreateNoteRequest req) {
        InvoiceEntity inv = findInvoice(invoiceId);
        boolean intra = "INTRA_STATE".equals(inv.getSupplyType());
        BigDecimal tax = req.taxableAmount().multiply(req.gstRate()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal cgst = intra ? tax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal sgst = intra ? tax.subtract(cgst) : BigDecimal.ZERO;
        BigDecimal igst = intra ? BigDecimal.ZERO : tax;
        BigDecimal total = req.taxableAmount().add(tax).setScale(2, RoundingMode.HALF_UP);

        CreditDebitNoteEntity note = new CreditDebitNoteEntity();
        note.setNoteNumber(("CREDIT".equals(noteType) ? "CN-" : "DN-") + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        note.setInvoiceId(invoiceId);
        note.setNoteType(noteType);
        note.setTaxableAmount(req.taxableAmount());
        note.setCgstAmount(cgst);
        note.setSgstAmount(sgst);
        note.setIgstAmount(igst);
        note.setTotalAmount(total);
        note.setReason(req.reason().trim());
        note = noteRepository.save(note);
        return toNoteResponse(note);
    }

    @Transactional(readOnly = true)
    public void sendInvoiceEmail(UUID invoiceId, String recipientOverride) {
        InvoiceEntity inv = findInvoice(invoiceId);
        String to = recipientOverride != null && !recipientOverride.isBlank() ? recipientOverride : inv.getCustomerEmail();
        if (to == null || to.isBlank()) {
            log.info("No recipient email configured for invoice {}", inv.getInvoiceNumber());
            return;
        }
        if (mailSender != null) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setTo(to);
                msg.setSubject("StoreSphere Tax Invoice " + inv.getInvoiceNumber());
                msg.setText("Thank you for shopping with StoreSphere. Grand Total: INR " + inv.getGrandTotal());
                mailSender.send(msg);
            } catch (Exception ex) {
                log.warn("SMTP delivery skipped for invoice {}: {}", inv.getInvoiceNumber(), ex.getMessage());
            }
        }
    }

    @Transactional(readOnly = true)
    public List<TaxRuleResponse> listTaxRules() {
        return taxRuleRepository.findAll().stream()
                .map(r -> new TaxRuleResponse(r.getId(), r.getHsnCode(), r.getDescription(), r.getGstRate()))
                .toList();
    }

    @Transactional
    public TaxRuleResponse upsertTaxRule(CreateTaxRuleRequest req) {
        GstTaxRuleEntity rule = taxRuleRepository.findByHsnCode(req.hsnCode().trim())
                .orElseGet(GstTaxRuleEntity::new);
        rule.setHsnCode(req.hsnCode().trim());
        rule.setDescription(req.description().trim());
        rule.setGstRate(req.gstRate());
        rule = taxRuleRepository.save(rule);
        return new TaxRuleResponse(rule.getId(), rule.getHsnCode(), rule.getDescription(), rule.getGstRate());
    }

    private String nextInvoiceNumber() {
        String fy = "FY" + String.valueOf(LocalDate.now().getYear()).substring(2);
        InvoiceSequenceEntity seq = sequenceRepository.findByKeyForUpdate(fy)
                .orElseGet(() -> {
                    InvoiceSequenceEntity s = new InvoiceSequenceEntity();
                    s.setSequenceKey(fy);
                    s.setNextVal(1L);
                    return sequenceRepository.saveAndFlush(s);
                });
        long num = seq.getNextVal();
        seq.setNextVal(num + 1);
        sequenceRepository.save(seq);
        return String.format("INV-%s-%06d", fy, num);
    }

    private InvoiceEntity findInvoice(UUID id) {
        return invoiceRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Invoice", id));
    }

    private InvoiceResponse toResponse(InvoiceEntity i) {
        List<InvoiceLineResponse> lines = lineRepository.findAllByInvoiceId(i.getId()).stream()
                .map(l -> new InvoiceLineResponse(
                        l.getId(), l.getSku(), l.getProductName(), l.getHsnCode(),
                        l.getQuantity(), l.getUnitPrice(), l.isTaxInclusive(), l.getGstRate(),
                        l.getTaxableValue(), l.getCgstAmount(), l.getSgstAmount(), l.getIgstAmount(), l.getLineTotal()
                ))
                .toList();
        List<NoteResponse> notes = noteRepository.findAllByInvoiceIdOrderByCreatedAtDesc(i.getId()).stream()
                .map(this::toNoteResponse)
                .toList();
        return new InvoiceResponse(
                i.getId(), i.getInvoiceNumber(), i.getOrderId(), i.getOrderNumber(),
                i.getStoreId(), i.getStoreName(), i.getStoreGstin(), i.getStoreStateCode(),
                i.getCustomerId(), i.getCustomerName(), i.getCustomerGstin(), i.getCustomerStateCode(),
                i.getSupplyType(), i.getTaxableValue(), i.getCgstTotal(), i.getSgstTotal(),
                i.getIgstTotal(), i.getDiscountTotal(), i.getGrandTotal(), i.getPdfS3Key(),
                i.getIssuedAt(), lines, notes
        );
    }

    private NoteResponse toNoteResponse(CreditDebitNoteEntity n) {
        return new NoteResponse(
                n.getId(), n.getNoteNumber(), n.getInvoiceId(), n.getNoteType(),
                n.getTaxableAmount(), n.getCgstAmount(), n.getSgstAmount(),
                n.getIgstAmount(), n.getTotalAmount(), n.getReason(), n.getCreatedAt()
        );
    }
}
