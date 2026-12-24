package com.storesphere.purchases.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.api.SortValidator;
import com.storesphere.common.event.DomainEvent;
import com.storesphere.common.exception.BusinessRuleException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ForbiddenException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.persistence.OutboxStatus;
import com.storesphere.common.security.StoreSphereRole;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.purchases.dto.PurchaseDtos.*;
import com.storesphere.purchases.entity.GoodsReceivedNoteEntity;
import com.storesphere.purchases.entity.GrnItemEntity;
import com.storesphere.purchases.entity.PurchaseOrderEntity;
import com.storesphere.purchases.entity.PurchaseOrderItemEntity;
import com.storesphere.purchases.entity.PurchaseOutboxEventEntity;
import com.storesphere.purchases.entity.PurchaseReturnEntity;
import com.storesphere.purchases.repository.GoodsReceivedNoteRepository;
import com.storesphere.purchases.repository.GrnItemRepository;
import com.storesphere.purchases.repository.PurchaseOrderItemRepository;
import com.storesphere.purchases.repository.PurchaseOrderRepository;
import com.storesphere.purchases.repository.PurchaseOutboxEventRepository;
import com.storesphere.purchases.repository.PurchaseReturnRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseService {

    private static final Logger log = LoggerFactory.getLogger(PurchaseService.class);
    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "poNumber", "totalAmount", "status");
    private static final String PURCHASE_TOPIC = "storesphere.purchase.events.v1";

    private final PurchaseOrderRepository poRepository;
    private final PurchaseOrderItemRepository poItemRepository;
    private final GoodsReceivedNoteRepository grnRepository;
    private final GrnItemRepository grnItemRepository;
    private final PurchaseReturnRepository returnRepository;
    private final PurchaseOutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${storesphere.procurement.l2-approval-threshold:50000.00}")
    private BigDecimal l2ApprovalThreshold;

    public PurchaseService(
            PurchaseOrderRepository poRepository,
            PurchaseOrderItemRepository poItemRepository,
            GoodsReceivedNoteRepository grnRepository,
            GrnItemRepository grnItemRepository,
            PurchaseReturnRepository returnRepository,
            PurchaseOutboxEventRepository outboxRepository,
            ObjectProvider<KafkaTemplate<String, Object>> kafkaProvider,
            ObjectMapper objectMapper
    ) {
        this.poRepository = poRepository;
        this.poItemRepository = poItemRepository;
        this.grnRepository = grnRepository;
        this.grnItemRepository = grnItemRepository;
        this.returnRepository = returnRepository;
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<PurchaseOrderResponse> listOrders(UUID supplierId, int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        Page<PurchaseOrderEntity> results = supplierId != null
                ? poRepository.findAllBySupplierIdOrderByCreatedAtDesc(supplierId, pageable)
                : poRepository.findAllByOrderByCreatedAtDesc(pageable);
        return results.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getOrder(UUID id) {
        return toResponse(findPo(id));
    }

    @Transactional
    public PurchaseOrderResponse createOrder(CreatePurchaseOrderRequest req) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;

        PurchaseOrderEntity po = new PurchaseOrderEntity();
        po.setPoNumber("PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        po.setSupplierId(req.supplierId());
        po.setDestinationId(req.destinationId());
        po.setDestinationType(req.destinationType() != null ? req.destinationType().toUpperCase() : "STORE");
        po.setExpectedDate(req.expectedDate());
        po.setNotes(req.notes());
        po.setStatus("PENDING");
        po = poRepository.save(po);

        for (PurchaseItemRequest itemReq : req.items()) {
            BigDecimal rate = itemReq.taxRate() != null ? itemReq.taxRate() : new BigDecimal("18.00");
            BigDecimal lineSub = itemReq.orderedQty().multiply(itemReq.unitCost()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal lineTax = lineSub.multiply(rate).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineSub);
            tax = tax.add(lineTax);

            PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
            item.setPoId(po.getId());
            item.setVariantId(itemReq.variantId());
            item.setSku(itemReq.sku().trim().toUpperCase());
            item.setProductName(itemReq.productName().trim());
            item.setOrderedQty(itemReq.orderedQty());
            item.setUnitCost(itemReq.unitCost());
            item.setTaxRate(rate);
            poItemRepository.save(item);
        }

        BigDecimal total = subtotal.add(tax).setScale(4, RoundingMode.HALF_UP);
        po.setSubtotal(subtotal);
        po.setTaxAmount(tax);
        po.setTotalAmount(total);
        po.setRequiresL2Approval(total.compareTo(l2ApprovalThreshold) > 0);
        po = poRepository.save(po);

        publishPurchaseEvent("PurchaseOrderCreatedEvent", po, Map.of("poId", po.getId(), "poNumber", po.getPoNumber(), "totalAmount", total));
        return toResponse(po);
    }

    @Transactional
    public PurchaseOrderResponse approveOrder(UUID id) {
        PurchaseOrderEntity po = findPo(id);
        if (!"PENDING".equals(po.getStatus()) && !"L1_APPROVED".equals(po.getStatus())) {
            throw new ConflictException("PO_NOT_APPROVABLE", "Purchase order cannot be approved from state " + po.getStatus());
        }
        UserContext ctx = UserContextHolder.requireCurrent();
        boolean isExecutiveApprover = ctx.hasRole(StoreSphereRole.SUPER_ADMIN)
                || ctx.hasRole(StoreSphereRole.ORG_ADMIN)
                || ctx.hasRole(StoreSphereRole.STORE_OWNER);

        if (po.isRequiresL2Approval()) {
            if ("PENDING".equals(po.getStatus()) && !isExecutiveApprover) {
                po.setStatus("L1_APPROVED");
                po.setApprovedL1By(ctx.userId());
                po = poRepository.save(po);
                return toResponse(po);
            }
            if (!isExecutiveApprover) {
                throw new ForbiddenException("L2_APPROVAL_REQUIRED",
                        "High-value PO above " + l2ApprovalThreshold + " requires ORG_ADMIN or STORE_OWNER L2 approval.");
            }
        }

        po.setStatus("CONFIRMED");
        po.setApprovedBy(ctx.userId());
        po.setApprovedAt(Instant.now());
        po = poRepository.save(po);
        publishPurchaseEvent("PurchaseOrderApprovedEvent", po, Map.of("poId", po.getId(), "poNumber", po.getPoNumber()));
        return toResponse(po);
    }

    @Transactional
    public PurchaseOrderResponse rejectOrder(UUID id, RejectPurchaseOrderRequest req) {
        PurchaseOrderEntity po = findPo(id);
        if (!"PENDING".equals(po.getStatus()) && !"L1_APPROVED".equals(po.getStatus())) {
            throw new ConflictException("PO_NOT_REJECTABLE", "Cannot reject PO in state " + po.getStatus());
        }
        po.setStatus("REJECTED");
        po.setRejectionReason(req.reason().trim());
        return toResponse(poRepository.save(po));
    }

    @Transactional
    public GrnResponse receiveGoods(UUID poId, CreateGrnRequest req) {
        PurchaseOrderEntity po = findPo(poId);
        if (!"CONFIRMED".equals(po.getStatus()) && !"PARTIALLY_RECEIVED".equals(po.getStatus())) {
            throw new ConflictException("PO_NOT_RECEIVABLE", "PO must be CONFIRMED or PARTIALLY_RECEIVED before GRN, got " + po.getStatus());
        }

        GoodsReceivedNoteEntity grn = new GoodsReceivedNoteEntity();
        grn.setGrnNumber("GRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        grn.setPoId(poId);
        grn.setReceivedBy(UserContextHolder.get().map(UserContext::userId).orElse(null));
        grn.setNotes(req.notes());
        grn = grnRepository.save(grn);

        BigDecimal receivedTotal = BigDecimal.ZERO;
        List<Map<String, Object>> eventItems = new ArrayList<>();

        for (GrnLineRequest line : req.items()) {
            String sku = line.sku().trim().toUpperCase();
            PurchaseOrderItemEntity poItem = poItemRepository.findByPoIdAndSkuIgnoreCase(poId, sku)
                    .orElseThrow(() -> ResourceNotFoundException.of("POItem", sku));

            BigDecimal newReceived = poItem.getReceivedQty().add(line.receivedQty());
            if (newReceived.compareTo(poItem.getOrderedQty()) > 0) {
                throw new BusinessRuleException("OVER_RECEIPT_NOT_ALLOWED",
                        "Received qty " + newReceived + " exceeds ordered qty " + poItem.getOrderedQty() + " for SKU " + sku);
            }
            poItem.setReceivedQty(newReceived);
            poItemRepository.save(poItem);

            GrnItemEntity grnItem = new GrnItemEntity();
            grnItem.setGrnId(grn.getId());
            grnItem.setPoItemId(poItem.getId());
            grnItem.setSku(sku);
            grnItem.setReceivedQty(line.receivedQty());
            grnItem.setUnitCost(poItem.getUnitCost());
            grnItem.setBatchNumber(line.batchNumber());
            grnItemRepository.save(grnItem);

            BigDecimal lineSub = line.receivedQty().multiply(poItem.getUnitCost());
            BigDecimal lineTax = lineSub.multiply(poItem.getTaxRate()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            receivedTotal = receivedTotal.add(lineSub).add(lineTax);

            eventItems.add(Map.of(
                    "sku", sku,
                    "productName", poItem.getProductName(),
                    "receivedQty", line.receivedQty(),
                    "unitCost", poItem.getUnitCost()
            ));
        }

        grn.setReceivedTotalAmount(receivedTotal.setScale(4, RoundingMode.HALF_UP));
        grn = grnRepository.save(grn);

        List<PurchaseOrderItemEntity> allItems = poItemRepository.findAllByPoId(poId);
        boolean allReceived = allItems.stream().allMatch(i -> i.getReceivedQty().compareTo(i.getOrderedQty()) >= 0);
        po.setStatus(allReceived ? "RECEIVED" : "PARTIALLY_RECEIVED");
        poRepository.save(po);

        publishPurchaseEvent("GoodsReceivedEvent", po, Map.of(
                "poId", po.getId(),
                "grnId", grn.getId(),
                "grnNumber", grn.getGrnNumber(),
                "supplierId", po.getSupplierId(),
                "destinationId", po.getDestinationId(),
                "receivedTotalAmount", grn.getReceivedTotalAmount(),
                "items", eventItems
        ));

        return new GrnResponse(grn.getId(), grn.getGrnNumber(), grn.getPoId(), grn.getReceivedTotalAmount(), grn.getReceivedAt(), grn.getNotes());
    }

    @Transactional
    public PurchaseReturnResponse createReturn(CreatePurchaseReturnRequest req) {
        PurchaseOrderEntity po = findPo(req.poId());
        String sku = req.sku().trim().toUpperCase();
        PurchaseOrderItemEntity item = poItemRepository.findByPoIdAndSkuIgnoreCase(req.poId(), sku)
                .orElseThrow(() -> ResourceNotFoundException.of("POItem", sku));
        if (req.quantity().compareTo(item.getReceivedQty()) > 0) {
            throw new BusinessRuleException("RETURN_EXCEEDS_RECEIVED",
                    "Return quantity " + req.quantity() + " exceeds received quantity " + item.getReceivedQty());
        }

        BigDecimal returnAmount = req.quantity().multiply(item.getUnitCost()).setScale(4, RoundingMode.HALF_UP);
        PurchaseReturnEntity ret = new PurchaseReturnEntity();
        ret.setReturnNumber("PRN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        ret.setPoId(po.getId());
        ret.setSupplierId(po.getSupplierId());
        ret.setSku(sku);
        ret.setQuantity(req.quantity());
        ret.setReturnAmount(returnAmount);
        ret.setReason(req.reason().trim());
        ret = returnRepository.save(ret);

        publishPurchaseEvent("PurchaseReturnEvent", po, Map.of(
                "poId", po.getId(),
                "supplierId", po.getSupplierId(),
                "sku", sku,
                "quantity", req.quantity(),
                "returnAmount", returnAmount
        ));

        return new PurchaseReturnResponse(
                ret.getId(), ret.getReturnNumber(), ret.getPoId(), ret.getSupplierId(),
                ret.getSku(), ret.getQuantity(), ret.getReturnAmount(), ret.getReason()
        );
    }

    private PurchaseOrderEntity findPo(UUID id) {
        return poRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("PurchaseOrder", id));
    }

    private void publishPurchaseEvent(String eventType, PurchaseOrderEntity po, Map<String, Object> payload) {
        try {
            UUID actorId = UserContextHolder.get().map(UserContext::userId).orElse(null);
            DomainEvent<Map<String, Object>> event = DomainEvent.of(
                    eventType, "purchase-management-service", po.getDestinationId(), actorId, payload);
            String json = objectMapper.writeValueAsString(event);

            PurchaseOutboxEventEntity outbox = new PurchaseOutboxEventEntity();
            outbox.setAggregateType("PurchaseOrder");
            outbox.setAggregateId(po.getId());
            outbox.setEventType(eventType);
            outbox.setTopic(PURCHASE_TOPIC);
            outbox.setPartitionKey(po.getId().toString());
            outbox.setPayload(json);
            if (kafkaTemplate != null) {
                try {
                    kafkaTemplate.send(PURCHASE_TOPIC, po.getId().toString(), json);
                    outbox.setStatus(OutboxStatus.PUBLISHED);
                    outbox.setPublishedAt(Instant.now());
                } catch (Exception ex) {
                    log.debug("Kafka unavailable, outbox remains PENDING: {}", ex.getMessage());
                }
            }
            outboxRepository.save(outbox);
        } catch (Exception ex) {
            log.warn("Failed recording purchase outbox event {}: {}", eventType, ex.getMessage());
        }
    }

    private PurchaseOrderResponse toResponse(PurchaseOrderEntity po) {
        List<PurchaseItemResponse> items = poItemRepository.findAllByPoId(po.getId()).stream()
                .map(i -> new PurchaseItemResponse(
                        i.getId(), i.getVariantId(), i.getSku(), i.getProductName(),
                        i.getOrderedQty(), i.getReceivedQty(), i.getUnitCost(), i.getTaxRate()
                ))
                .toList();
        return new PurchaseOrderResponse(
                po.getId(), po.getPoNumber(), po.getSupplierId(), po.getDestinationId(),
                po.getDestinationType(), po.getStatus(), po.isRequiresL2Approval(),
                po.getSubtotal(), po.getTaxAmount(), po.getTotalAmount(),
                po.getExpectedDate(), po.getApprovedBy(), po.getApprovedAt(), items
        );
    }
}
