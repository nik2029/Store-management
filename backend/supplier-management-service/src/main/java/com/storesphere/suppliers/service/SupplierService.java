package com.storesphere.suppliers.service;

import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.BusinessRuleException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.suppliers.dto.SupplierDtos.*;
import com.storesphere.suppliers.entity.SupplierCatalogItemEntity;
import com.storesphere.suppliers.entity.SupplierEntity;
import com.storesphere.suppliers.entity.SupplierLedgerEntryEntity;
import com.storesphere.suppliers.entity.SupplierPaymentEntity;
import com.storesphere.suppliers.repository.SupplierCatalogItemRepository;
import com.storesphere.suppliers.repository.SupplierLedgerEntryRepository;
import com.storesphere.suppliers.repository.SupplierPaymentRepository;
import com.storesphere.suppliers.repository.SupplierRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class SupplierService {

    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "legalName", "code", "ratingScore", "outstandingBalance");

    private final SupplierRepository supplierRepository;
    private final SupplierCatalogItemRepository catalogRepository;
    private final SupplierLedgerEntryRepository ledgerRepository;
    private final SupplierPaymentRepository paymentRepository;

    public SupplierService(
            SupplierRepository supplierRepository,
            SupplierCatalogItemRepository catalogRepository,
            SupplierLedgerEntryRepository ledgerRepository,
            SupplierPaymentRepository paymentRepository
    ) {
        this.supplierRepository = supplierRepository;
        this.catalogRepository = catalogRepository;
        this.ledgerRepository = ledgerRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public Page<SupplierResponse> listSuppliers(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return supplierRepository.findAllByDeletedAtIsNull(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public SupplierResponse getSupplier(UUID id) {
        return toResponse(findActive(id));
    }

    @Transactional
    public SupplierResponse createSupplier(CreateSupplierRequest req) {
        String code = req.code().trim().toUpperCase();
        if (supplierRepository.existsByCodeIgnoreCaseAndDeletedAtIsNull(code)) {
            throw new ConflictException("SUPPLIER_CODE_EXISTS", "Supplier code already exists: " + code);
        }
        SupplierEntity s = new SupplierEntity();
        s.setCode(code);
        s.setLegalName(req.legalName().trim());
        s.setGstin(req.gstin().trim().toUpperCase());
        s.setContactName(req.contactName().trim());
        s.setEmail(req.email().trim().toLowerCase());
        s.setPhone(req.phone().trim());
        s.setCity(req.city().trim());
        s.setStateCode(req.stateCode().trim().toUpperCase());
        s.setKycStatus("VERIFIED");
        return toResponse(supplierRepository.save(s));
    }

    @Transactional
    public SupplierResponse updateSupplier(UUID id, UpdateSupplierRequest req) {
        SupplierEntity s = findActive(id);
        if (req.contactName() != null && !req.contactName().isBlank()) s.setContactName(req.contactName().trim());
        if (req.email() != null && !req.email().isBlank()) s.setEmail(req.email().trim().toLowerCase());
        if (req.phone() != null && !req.phone().isBlank()) s.setPhone(req.phone().trim());
        if (req.city() != null && !req.city().isBlank()) s.setCity(req.city().trim());
        if (req.kycStatus() != null && !req.kycStatus().isBlank()) s.setKycStatus(req.kycStatus().trim().toUpperCase());
        if (req.status() != null && !req.status().isBlank()) s.setStatus(req.status().trim().toUpperCase());
        return toResponse(supplierRepository.save(s));
    }

    @Transactional
    public void softDeleteSupplier(UUID id) {
        SupplierEntity s = findActive(id);
        s.markDeleted(UserContextHolder.get().map(UserContext::userId).orElse(null));
        supplierRepository.save(s);
    }

    @Transactional(readOnly = true)
    public List<SupplierCatalogItemResponse> listCatalog(UUID supplierId) {
        findActive(supplierId);
        return catalogRepository.findAllBySupplierIdOrderBySkuAsc(supplierId).stream().map(this::toCatalogResponse).toList();
    }

    @Transactional
    public SupplierCatalogItemResponse addCatalogItem(UUID supplierId, AddSupplierCatalogItemRequest req) {
        findActive(supplierId);
        String sku = req.sku().trim().toUpperCase();
        SupplierCatalogItemEntity item = catalogRepository.findBySupplierIdAndSkuIgnoreCase(supplierId, sku)
                .orElseGet(SupplierCatalogItemEntity::new);
        item.setSupplierId(supplierId);
        item.setVariantId(req.variantId());
        item.setSku(sku);
        item.setSupplierSku(req.supplierSku());
        item.setProductName(req.productName().trim());
        item.setUnitCost(req.unitCost());
        item.setLeadTimeDays(req.leadTimeDays() != null ? req.leadTimeDays() : 7);
        item.setMinOrderQty(req.minOrderQty() != null ? req.minOrderQty() : BigDecimal.ONE);
        return toCatalogResponse(catalogRepository.save(item));
    }

    @Transactional
    public LedgerEntryResponse recordPayable(UUID supplierId, RecordPayableRequest req) {
        SupplierEntity s = supplierRepository.findByIdForUpdate(supplierId)
                .orElseThrow(() -> ResourceNotFoundException.of("Supplier", supplierId));

        BigDecimal newBalance = s.getOutstandingBalance().add(req.amount());
        s.setOutstandingBalance(newBalance);
        s.setTotalPurchases(s.getTotalPurchases().add(req.amount()));
        supplierRepository.save(s);

        SupplierLedgerEntryEntity entry = new SupplierLedgerEntryEntity();
        entry.setSupplierId(supplierId);
        entry.setEntryType("PO_INVOICE");
        entry.setReferenceNumber(req.referenceNumber());
        entry.setDebitAmount(req.amount());
        entry.setCreditAmount(BigDecimal.ZERO);
        entry.setBalanceAfter(newBalance);
        entry.setNotes(req.notes());
        return toLedgerResponse(ledgerRepository.save(entry));
    }

    @Transactional
    public SupplierPaymentResponse recordPayment(UUID supplierId, RecordSupplierPaymentRequest req) {
        SupplierEntity s = supplierRepository.findByIdForUpdate(supplierId)
                .orElseThrow(() -> ResourceNotFoundException.of("Supplier", supplierId));

        if (req.amount().compareTo(s.getOutstandingBalance()) > 0) {
            throw new BusinessRuleException("PAYMENT_EXCEEDS_OUTSTANDING",
                    "Payment amount " + req.amount() + " exceeds outstanding balance " + s.getOutstandingBalance());
        }

        BigDecimal newBalance = s.getOutstandingBalance().subtract(req.amount());
        s.setOutstandingBalance(newBalance);
        s.setTotalPaid(s.getTotalPaid().add(req.amount()));
        supplierRepository.save(s);

        String ref = (req.paymentRef() != null && !req.paymentRef().isBlank())
                ? req.paymentRef().trim().toUpperCase()
                : "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        SupplierPaymentEntity payment = new SupplierPaymentEntity();
        payment.setSupplierId(supplierId);
        payment.setPaymentRef(ref);
        payment.setAmount(req.amount());
        payment.setMethod(req.method().trim().toUpperCase());
        payment.setPaidAt(Instant.now());
        payment.setNotes(req.notes());
        payment = paymentRepository.save(payment);

        SupplierLedgerEntryEntity entry = new SupplierLedgerEntryEntity();
        entry.setSupplierId(supplierId);
        entry.setEntryType("PAYMENT");
        entry.setReferenceNumber(ref);
        entry.setDebitAmount(BigDecimal.ZERO);
        entry.setCreditAmount(req.amount());
        entry.setBalanceAfter(newBalance);
        entry.setNotes(req.notes());
        ledgerRepository.save(entry);

        return new SupplierPaymentResponse(
                payment.getId(), payment.getSupplierId(), payment.getPaymentRef(),
                payment.getAmount(), payment.getMethod(), payment.getPaidAt(), payment.getNotes()
        );
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> getLedger(UUID supplierId) {
        findActive(supplierId);
        return ledgerRepository.findAllBySupplierIdOrderByCreatedAtDesc(supplierId).stream()
                .map(this::toLedgerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SupplierPerformanceResponse getPerformance(UUID supplierId) {
        SupplierEntity s = findActive(supplierId);
        int skus = catalogRepository.findAllBySupplierIdOrderBySkuAsc(supplierId).size();
        return new SupplierPerformanceResponse(
                s.getId(), s.getCode(), s.getLegalName(), s.getRatingScore(),
                s.getOnTimePct(), s.getTotalPurchases(), s.getTotalPaid(), s.getOutstandingBalance(), skus
        );
    }

    private SupplierEntity findActive(UUID id) {
        return supplierRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Supplier", id));
    }

    private SupplierResponse toResponse(SupplierEntity s) {
        List<SupplierCatalogItemResponse> catalog = catalogRepository.findAllBySupplierIdOrderBySkuAsc(s.getId())
                .stream().map(this::toCatalogResponse).toList();
        return new SupplierResponse(
                s.getId(), s.getCode(), s.getLegalName(), s.getGstin(),
                s.getContactName(), s.getEmail(), s.getPhone(), s.getCity(),
                s.getStateCode(), s.getKycStatus(), s.getRatingScore(), s.getOnTimePct(),
                s.getOutstandingBalance(), s.getStatus(), catalog
        );
    }

    private SupplierCatalogItemResponse toCatalogResponse(SupplierCatalogItemEntity c) {
        return new SupplierCatalogItemResponse(
                c.getId(), c.getSupplierId(), c.getVariantId(), c.getSku(),
                c.getSupplierSku(), c.getProductName(), c.getUnitCost(), c.getLeadTimeDays(), c.getMinOrderQty()
        );
    }

    private LedgerEntryResponse toLedgerResponse(SupplierLedgerEntryEntity e) {
        return new LedgerEntryResponse(
                e.getId(), e.getEntryType(), e.getReferenceNumber(),
                e.getDebitAmount(), e.getCreditAmount(), e.getBalanceAfter(), e.getNotes(), e.getCreatedAt()
        );
    }
}
