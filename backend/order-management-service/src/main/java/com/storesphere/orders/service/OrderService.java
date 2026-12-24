package com.storesphere.orders.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.api.SortValidator;
import com.storesphere.common.event.DomainEvent;
import com.storesphere.common.exception.BusinessRuleException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.persistence.OutboxStatus;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.orders.dto.OrderDtos.*;
import com.storesphere.orders.entity.OrderEntity;
import com.storesphere.orders.entity.OrderItemEntity;
import com.storesphere.orders.entity.OrderOutboxEventEntity;
import com.storesphere.orders.entity.OrderStatus;
import com.storesphere.orders.entity.OrderStatusHistoryEntity;
import com.storesphere.orders.entity.PosRegisterEntity;
import com.storesphere.orders.entity.PosShiftEntity;
import com.storesphere.orders.repository.OrderItemRepository;
import com.storesphere.orders.repository.OrderOutboxEventRepository;
import com.storesphere.orders.repository.OrderRepository;
import com.storesphere.orders.repository.OrderStatusHistoryRepository;
import com.storesphere.orders.repository.PosRegisterRepository;
import com.storesphere.orders.repository.PosShiftRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "orderNumber", "grandTotal", "status");
    private static final String ORDER_TOPIC = "storesphere.order.events.v1";

    private final OrderRepository orderRepository;
    private final OrderItemRepository itemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final PosRegisterRepository registerRepository;
    private final PosShiftRepository shiftRepository;
    private final OrderOutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final RestClient restClient = RestClient.create();

    @Value("${storesphere.saga.sync-calls-enabled:false}")
    private boolean syncCallsEnabled;

    @Value("${storesphere.saga.inventory-service-uri:http://localhost:8086}")
    private String inventoryServiceUri;

    @Value("${storesphere.saga.discount-service-uri:http://localhost:8094}")
    private String discountServiceUri;

    @Value("${storesphere.saga.payment-service-uri:http://localhost:8091}")
    private String paymentServiceUri;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository itemRepository,
            OrderStatusHistoryRepository historyRepository,
            PosRegisterRepository registerRepository,
            PosShiftRepository shiftRepository,
            OrderOutboxEventRepository outboxRepository,
            ObjectProvider<KafkaTemplate<String, Object>> kafkaProvider,
            ObjectMapper objectMapper
    ) {
        this.orderRepository = orderRepository;
        this.itemRepository = itemRepository;
        this.historyRepository = historyRepository;
        this.registerRepository = registerRepository;
        this.shiftRepository = shiftRepository;
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listOrders(UUID storeId, int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        Page<OrderEntity> orders = storeId != null
                ? orderRepository.findAllByStoreIdOrderByCreatedAtDesc(storeId, pageable)
                : orderRepository.findAllByOrderByCreatedAtDesc(pageable);
        return orders.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID id) {
        return toResponse(findOrder(id));
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest req, String headerIdemKey) {
        return createOrderInternal(req, null, headerIdemKey);
    }

    private OrderResponse createOrderInternal(CreateOrderRequest req, UUID posShiftId, String headerIdemKey) {
        String idemKey = (headerIdemKey != null && !headerIdemKey.isBlank())
                ? headerIdemKey.trim()
                : (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                    ? req.idempotencyKey().trim()
                    : UUID.randomUUID().toString());

        var existing = orderRepository.findByIdempotencyKey(idemKey);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        String storeState = req.storeStateCode() != null ? req.storeStateCode().trim().toUpperCase() : "27";
        String custState = req.customerStateCode() != null ? req.customerStateCode().trim().toUpperCase() : storeState;
        boolean intraState = storeState.equals(custState);

        OrderEntity order = new OrderEntity();
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setStoreId(req.storeId());
        order.setCustomerId(req.customerId());
        order.setCustomerName(req.customerName());
        order.setStoreStateCode(storeState);
        order.setCustomerStateCode(custState);
        order.setPosShiftId(posShiftId);
        order.setChannel(req.channel().trim().toUpperCase());
        order.setStatus(OrderStatus.CREATED);
        order.setIdempotencyKey(idemKey);
        order.setCouponCode(req.couponCode());
        order.setPaymentMethod(req.paymentMethod() != null ? req.paymentMethod().trim().toUpperCase() : "UPI");
        order = orderRepository.save(order);

        for (OrderItemRequest ir : req.items()) {
            BigDecimal unitPrice = ir.unitPrice() != null ? ir.unitPrice() : new BigDecimal("100.00");
            BigDecimal gstRate = ir.gstRate() != null ? ir.gstRate() : new BigDecimal("18.00");
            BigDecimal lineSub = ir.quantity().multiply(unitPrice).setScale(4, RoundingMode.HALF_UP);
            BigDecimal lineTax = lineSub.multiply(gstRate).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);

            BigDecimal cgst = intraState ? lineTax.divide(BigDecimal.valueOf(2), 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            BigDecimal sgst = intraState ? lineTax.subtract(cgst) : BigDecimal.ZERO;
            BigDecimal igst = intraState ? BigDecimal.ZERO : lineTax;

            OrderItemEntity item = new OrderItemEntity();
            item.setOrderId(order.getId());
            item.setVariantId(ir.variantId());
            item.setSku(ir.sku().trim().toUpperCase());
            item.setProductName(ir.productName() != null ? ir.productName().trim() : item.getSku());
            item.setHsnCode(ir.hsnCode());
            item.setQuantity(ir.quantity());
            item.setUnitPrice(unitPrice);
            item.setGstRate(gstRate);
            item.setCgstAmount(cgst);
            item.setSgstAmount(sgst);
            item.setIgstAmount(igst);
            item.setLineTotal(lineSub.add(lineTax));
            itemRepository.save(item);
        }

        order.setDiscountAmount(req.discountAmount() != null ? req.discountAmount() : BigDecimal.ZERO);
        recalculateTotals(order);

        recordHistory(order.getId(), null, OrderStatus.CREATED.name(), "Order initialized");

        // Optional synchronous Saga step: reserve inventory & lock coupon when sync calls are enabled
        if (syncCallsEnabled) {
            reserveStockSync(order, req.items(), idemKey);
            if (req.couponCode() != null && !req.couponCode().isBlank()) {
                lockCouponSync(order, req.couponCode());
            }
        }

        boolean isCashPos = "POS".equals(order.getChannel()) && "CASH".equals(order.getPaymentMethod());
        OrderStatus nextStatus = isCashPos ? OrderStatus.PAYMENT_CONFIRMED : OrderStatus.PENDING_PAYMENT;
        order.getStatus().validateTransition(nextStatus);
        order.setStatus(nextStatus);
        order = orderRepository.save(order);
        recordHistory(order.getId(), OrderStatus.CREATED.name(), nextStatus.name(),
                isCashPos ? "POS cash payment settled" : "Awaiting payment confirmation");

        if (isCashPos) {
            publishOrderEvent("OrderConfirmedEvent", order);
        } else {
            publishOrderEvent("OrderCreatedEvent", order);
        }
        return toResponse(order);
    }

    @Transactional
    public OrderResponse transitionOrder(UUID id, TransitionOrderRequest req) {
        OrderEntity order = findOrder(id);
        OrderStatus prev = order.getStatus();
        prev.validateTransition(req.targetStatus());

        order.setStatus(req.targetStatus());
        if (req.trackingNumber() != null && !req.trackingNumber().isBlank()) {
            order.setTrackingNumber(req.trackingNumber().trim());
        }
        order = orderRepository.save(order);
        recordHistory(order.getId(), prev.name(), req.targetStatus().name(),
                req.reason() != null ? req.reason() : "Transitioned to " + req.targetStatus());

        if (req.targetStatus() == OrderStatus.PAYMENT_CONFIRMED || req.targetStatus() == OrderStatus.PROCESSING) {
            publishOrderEvent("OrderConfirmedEvent", order);
        } else if (req.targetStatus() == OrderStatus.CANCELLED) {
            publishOrderEvent("OrderCancelledEvent", order);
        } else if (req.targetStatus() == OrderStatus.RETURNED) {
            publishOrderEvent("OrderReturnedEvent", order);
        } else {
            publishOrderEvent("OrderStatusChangedEvent", order);
        }
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(UUID id, CancelOrderRequest req) {
        OrderEntity order = findOrder(id);
        OrderStatus prev = order.getStatus();
        prev.validateTransition(OrderStatus.CANCELLED);

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(req != null ? req.reason() : "Cancelled");
        order = orderRepository.save(order);
        recordHistory(order.getId(), prev.name(), OrderStatus.CANCELLED.name(), order.getCancellationReason());

        if (syncCallsEnabled) {
            try {
                restClient.post()
                        .uri(inventoryServiceUri + "/internal/v1/inventory/release")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("orderId", order.getId()))
                        .retrieve()
                        .toBodilessEntity();
            } catch (Exception ex) {
                log.warn("Inventory release fallback warning for order {}: {}", order.getId(), ex.getMessage());
            }
        }

        publishOrderEvent("OrderCancelledEvent", order);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse partialCancel(UUID id, PartialCancelRequest req) {
        OrderEntity order = findOrder(id);
        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.REFUNDED) {
            throw new ConflictException("PARTIAL_CANCEL_NOT_ALLOWED",
                    "Partial cancellation is not allowed when order is in state " + order.getStatus());
        }

        boolean intraState = order.getStoreStateCode().equals(order.getCustomerStateCode());
        for (PartialCancelLine line : req.items()) {
            String sku = line.sku().trim().toUpperCase();
            OrderItemEntity item = itemRepository.findByOrderIdAndSkuIgnoreCase(id, sku)
                    .orElseThrow(() -> ResourceNotFoundException.of("OrderItem", sku));
            if (line.cancelQty().compareTo(item.getActiveQuantity()) > 0) {
                throw new BusinessRuleException("CANCEL_QTY_EXCEEDS_ACTIVE",
                        "Cannot cancel " + line.cancelQty() + " of " + sku + "; active qty is " + item.getActiveQuantity());
            }
            item.setCancelledQty(item.getCancelledQty().add(line.cancelQty()));

            BigDecimal activeQty = item.getActiveQuantity();
            BigDecimal lineSub = activeQty.multiply(item.getUnitPrice()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal lineTax = lineSub.multiply(item.getGstRate()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal cgst = intraState ? lineTax.divide(BigDecimal.valueOf(2), 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            BigDecimal sgst = intraState ? lineTax.subtract(cgst) : BigDecimal.ZERO;
            BigDecimal igst = intraState ? BigDecimal.ZERO : lineTax;

            item.setCgstAmount(cgst);
            item.setSgstAmount(sgst);
            item.setIgstAmount(igst);
            item.setLineTotal(lineSub.add(lineTax));
            itemRepository.save(item);
        }

        recalculateTotals(order);
        recordHistory(order.getId(), order.getStatus().name(), order.getStatus().name(),
                "PARTIAL_CANCELLATION: " + (req.reason() != null ? req.reason() : "Line items cancelled"));
        publishOrderEvent("OrderPartiallyCancelledEvent", order);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse initiateReturn(UUID id, ReturnOrderRequest req) {
        return transitionOrder(id, new TransitionOrderRequest(OrderStatus.RETURN_REQUESTED, null, req.reason()));
    }

    @Transactional
    public void handlePaymentResult(UUID orderId, boolean success) {
        orderRepository.findById(orderId).ifPresent(order -> {
            if (success && order.getStatus() == OrderStatus.PENDING_PAYMENT) {
                order.setStatus(OrderStatus.PAYMENT_CONFIRMED);
                orderRepository.save(order);
                recordHistory(orderId, OrderStatus.PENDING_PAYMENT.name(), OrderStatus.PAYMENT_CONFIRMED.name(), "Payment webhook confirmed");
                publishOrderEvent("OrderConfirmedEvent", order);
            } else if (!success && order.getStatus() == OrderStatus.PENDING_PAYMENT) {
                order.setStatus(OrderStatus.CANCELLED);
                order.setCancellationReason("Payment failed");
                orderRepository.save(order);
                recordHistory(orderId, OrderStatus.PENDING_PAYMENT.name(), OrderStatus.CANCELLED.name(), "Payment failed");
                publishOrderEvent("OrderCancelledEvent", order);
            }
        });
    }

    // --- POS Register & Shift Management ---

    @Transactional(readOnly = true)
    public List<PosRegisterResponse> listRegisters(UUID storeId) {
        List<PosRegisterEntity> list = storeId != null
                ? registerRepository.findAllByStoreId(storeId)
                : registerRepository.findAll();
        return list.stream()
                .map(r -> new PosRegisterResponse(r.getId(), r.getStoreId(), r.getRegisterCode(), r.getLabel(), r.isActive()))
                .toList();
    }

    @Transactional
    public PosRegisterResponse createRegister(CreatePosRegisterRequest req) {
        String code = req.registerCode().trim().toUpperCase();
        if (registerRepository.existsByRegisterCodeIgnoreCase(code)) {
            throw new ConflictException("REGISTER_CODE_EXISTS", "POS register code already exists: " + code);
        }
        PosRegisterEntity r = new PosRegisterEntity();
        r.setStoreId(req.storeId());
        r.setRegisterCode(code);
        r.setLabel(req.label().trim());
        r = registerRepository.save(r);
        return new PosRegisterResponse(r.getId(), r.getStoreId(), r.getRegisterCode(), r.getLabel(), r.isActive());
    }

    @Transactional
    public PosShiftResponse openShift(UUID registerId, OpenPosShiftRequest req) {
        PosRegisterEntity register = registerRepository.findById(registerId)
                .orElseThrow(() -> ResourceNotFoundException.of("PosRegister", registerId));

        if (shiftRepository.findByRegisterIdAndStatus(registerId, "OPEN").isPresent()) {
            throw new ConflictException("SHIFT_ALREADY_OPEN", "An open shift already exists on register " + register.getRegisterCode());
        }

        UUID cashierId = UserContextHolder.get().map(UserContext::userId).orElse(UUID.randomUUID());
        PosShiftEntity shift = new PosShiftEntity();
        shift.setRegisterId(registerId);
        shift.setStoreId(register.getStoreId());
        shift.setCashierId(cashierId);
        shift.setOpeningCash(req.openingCash());
        shift.setExpectedCash(req.openingCash());
        shift.setStatus("OPEN");
        shift.setOpenedAt(Instant.now());
        return toShiftResponse(shiftRepository.save(shift));
    }

    @Transactional
    public PosShiftResponse closeShift(UUID shiftId, ClosePosShiftRequest req) {
        PosShiftEntity shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> ResourceNotFoundException.of("PosShift", shiftId));
        if (!"OPEN".equals(shift.getStatus())) {
            throw new ConflictException("SHIFT_ALREADY_CLOSED", "Shift is already closed.");
        }
        BigDecimal expected = shift.getOpeningCash().add(shift.getCashSales());
        shift.setExpectedCash(expected);
        shift.setCountedCash(req.countedCash());
        shift.setDiscrepancy(req.countedCash().subtract(expected));
        shift.setStatus("CLOSED");
        shift.setClosedAt(Instant.now());
        return toShiftResponse(shiftRepository.save(shift));
    }

    @Transactional(readOnly = true)
    public List<PosShiftResponse> listShifts() {
        return shiftRepository.findAllByOrderByOpenedAtDesc().stream().map(this::toShiftResponse).toList();
    }

    @Transactional
    public OrderResponse posCheckout(PosCheckoutRequest req, String headerIdemKey) {
        PosShiftEntity shift = shiftRepository.findById(req.shiftId())
                .orElseThrow(() -> ResourceNotFoundException.of("PosShift", req.shiftId()));
        if (!"OPEN".equals(shift.getStatus())) {
            throw new ConflictException("SHIFT_NOT_OPEN", "POS shift must be OPEN for checkout.");
        }

        OrderResponse order = createOrderInternal(
                new CreateOrderRequest(
                        shift.getStoreId(),
                        req.customerId(),
                        req.customerName(),
                        req.customerStateCode(),
                        req.storeStateCode(),
                        "POS",
                        req.couponCode(),
                        req.discountAmount(),
                        req.paymentMethod(),
                        req.idempotencyKey(),
                        req.items()
                ),
                shift.getId(),
                headerIdemKey
        );

        if ("CASH".equalsIgnoreCase(req.paymentMethod())) {
            shift.setCashSales(shift.getCashSales().add(order.grandTotal()));
            shift.setExpectedCash(shift.getOpeningCash().add(shift.getCashSales()));
        } else {
            shift.setUpiCardSales(shift.getUpiCardSales().add(order.grandTotal()));
        }
        shiftRepository.save(shift);
        return order;
    }

    private void recalculateTotals(OrderEntity order) {
        List<OrderItemEntity> items = itemRepository.findAllByOrderId(order.getId());
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;
        BigDecimal igst = BigDecimal.ZERO;
        for (OrderItemEntity item : items) {
            subtotal = subtotal.add(item.getActiveQuantity().multiply(item.getUnitPrice()));
            cgst = cgst.add(item.getCgstAmount());
            sgst = sgst.add(item.getSgstAmount());
            igst = igst.add(item.getIgstAmount());
        }
        BigDecimal tax = cgst.add(sgst).add(igst);
        BigDecimal grandTotal = subtotal.add(tax).subtract(order.getDiscountAmount()).max(BigDecimal.ZERO);
        order.setSubtotal(subtotal.setScale(4, RoundingMode.HALF_UP));
        order.setCgstAmount(cgst.setScale(4, RoundingMode.HALF_UP));
        order.setSgstAmount(sgst.setScale(4, RoundingMode.HALF_UP));
        order.setIgstAmount(igst.setScale(4, RoundingMode.HALF_UP));
        order.setTaxAmount(tax.setScale(4, RoundingMode.HALF_UP));
        order.setGrandTotal(grandTotal.setScale(4, RoundingMode.HALF_UP));
        orderRepository.save(order);
    }

    private void reserveStockSync(OrderEntity order, List<OrderItemRequest> items, String idemKey) {
        List<Map<String, Object>> lines = items.stream()
                .map(i -> Map.<String, Object>of("sku", i.sku(), "quantity", i.quantity()))
                .toList();
        restClient.post()
                .uri(inventoryServiceUri + "/internal/v1/inventory/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", idemKey)
                .body(Map.of("locationId", order.getStoreId(), "orderId", order.getId(), "items", lines))
                .retrieve()
                .toBodilessEntity();
    }

    private void lockCouponSync(OrderEntity order, String couponCode) {
        restClient.post()
                .uri(discountServiceUri + "/internal/v1/discounts/lock")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "couponCode", couponCode,
                        "orderId", order.getId(),
                        "storeId", order.getStoreId(),
                        "orderAmount", order.getSubtotal()
                ))
                .retrieve()
                .toBodilessEntity();
    }

    private void recordHistory(UUID orderId, String from, String to, String reason) {
        OrderStatusHistoryEntity h = new OrderStatusHistoryEntity();
        h.setOrderId(orderId);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setReason(reason);
        h.setActorId(UserContextHolder.get().map(UserContext::userId).orElse(null));
        historyRepository.save(h);
    }

    private void publishOrderEvent(String eventType, OrderEntity order) {
        try {
            UUID actorId = UserContextHolder.get().map(UserContext::userId).orElse(null);
            List<Map<String, Object>> items = itemRepository.findAllByOrderId(order.getId()).stream()
                    .map(i -> Map.<String, Object>of(
                            "sku", i.getSku(),
                            "productName", i.getProductName(),
                            "hsnCode", i.getHsnCode() != null ? i.getHsnCode() : "9999",
                            "quantity", i.getActiveQuantity(),
                            "unitPrice", i.getUnitPrice(),
                            "gstRate", i.getGstRate()
                    ))
                    .toList();

            Map<String, Object> payload = new java.util.HashMap<>();
            payload.put("orderId", order.getId());
            payload.put("orderNumber", order.getOrderNumber());
            payload.put("storeId", order.getStoreId());
            payload.put("storeStateCode", order.getStoreStateCode());
            payload.put("customerId", order.getCustomerId());
            payload.put("customerName", order.getCustomerName() != null ? order.getCustomerName() : "Walk-in Customer");
            payload.put("customerStateCode", order.getCustomerStateCode());
            payload.put("channel", order.getChannel());
            payload.put("status", order.getStatus().name());
            payload.put("subtotal", order.getSubtotal());
            payload.put("discountAmount", order.getDiscountAmount());
            payload.put("taxAmount", order.getTaxAmount());
            payload.put("cgstAmount", order.getCgstAmount());
            payload.put("sgstAmount", order.getSgstAmount());
            payload.put("igstAmount", order.getIgstAmount());
            payload.put("grandTotal", order.getGrandTotal());
            payload.put("items", items);

            DomainEvent<Map<String, Object>> event = DomainEvent.of(
                    eventType, "order-management-service", order.getStoreId(), actorId, payload);
            String json = objectMapper.writeValueAsString(event);

            OrderOutboxEventEntity outbox = new OrderOutboxEventEntity();
            outbox.setAggregateType("Order");
            outbox.setAggregateId(order.getId());
            outbox.setEventType(eventType);
            outbox.setTopic(ORDER_TOPIC);
            outbox.setPartitionKey(order.getId().toString());
            outbox.setPayload(json);
            if (kafkaTemplate != null) {
                try {
                    kafkaTemplate.send(ORDER_TOPIC, order.getId().toString(), json);
                    outbox.setStatus(OutboxStatus.PUBLISHED);
                    outbox.setPublishedAt(Instant.now());
                } catch (Exception ex) {
                    log.debug("Kafka unavailable, outbox remains PENDING: {}", ex.getMessage());
                }
            }
            outboxRepository.save(outbox);
        } catch (Exception ex) {
            log.warn("Failed recording order outbox event {}: {}", eventType, ex.getMessage());
        }
    }

    private OrderEntity findOrder(UUID id) {
        return orderRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Order", id));
    }

    private OrderResponse toResponse(OrderEntity o) {
        List<OrderItemResponse> items = itemRepository.findAllByOrderId(o.getId()).stream()
                .map(i -> new OrderItemResponse(
                        i.getId(), i.getVariantId(), i.getSku(), i.getProductName(), i.getHsnCode(),
                        i.getQuantity(), i.getCancelledQty(), i.getUnitPrice(), i.getGstRate(),
                        i.getCgstAmount(), i.getSgstAmount(), i.getIgstAmount(), i.getLineTotal()
                ))
                .toList();
        List<StatusHistoryResponse> history = historyRepository.findAllByOrderIdOrderByCreatedAtAsc(o.getId()).stream()
                .map(h -> new StatusHistoryResponse(h.getFromStatus(), h.getToStatus(), h.getReason(), h.getActorId(), h.getCreatedAt()))
                .toList();
        return new OrderResponse(
                o.getId(), o.getOrderNumber(), o.getStoreId(), o.getCustomerId(), o.getCustomerName(),
                o.getChannel(), o.getStatus(), o.getIdempotencyKey(), o.getCouponCode(),
                o.getPaymentMethod(), o.getTrackingNumber(), o.getSubtotal(), o.getDiscountAmount(),
                o.getTaxAmount(), o.getCgstAmount(), o.getSgstAmount(), o.getIgstAmount(), o.getGrandTotal(),
                o.getCreatedAt(), items, history
        );
    }

    private PosShiftResponse toShiftResponse(PosShiftEntity s) {
        return new PosShiftResponse(
                s.getId(), s.getRegisterId(), s.getStoreId(), s.getCashierId(),
                s.getOpeningCash(), s.getCashSales(), s.getUpiCardSales(), s.getExpectedCash(),
                s.getCountedCash(), s.getDiscrepancy(), s.getStatus(), s.getOpenedAt(), s.getClosedAt()
        );
    }
}
