package com.storesphere.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.api.SortValidator;
import com.storesphere.common.event.DomainEvent;
import com.storesphere.common.exception.BadRequestException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.persistence.OutboxStatus;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.inventory.dto.InventoryDtos.*;
import com.storesphere.inventory.entity.InventoryBatchEntity;
import com.storesphere.inventory.entity.InventoryItemEntity;
import com.storesphere.inventory.entity.InventoryOutboxEventEntity;
import com.storesphere.inventory.entity.StockMovementEntity;
import com.storesphere.inventory.entity.StockReservationEntity;
import com.storesphere.inventory.entity.StockTransferEntity;
import com.storesphere.inventory.repository.InventoryBatchRepository;
import com.storesphere.inventory.repository.InventoryItemRepository;
import com.storesphere.inventory.repository.InventoryOutboxEventRepository;
import com.storesphere.inventory.repository.StockMovementRepository;
import com.storesphere.inventory.repository.StockReservationRepository;
import com.storesphere.inventory.repository.StockTransferRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "sku", "onHandQty", "reservedQty");
    private static final String INVENTORY_TOPIC = "storesphere.inventory.events.v1";
    private static final Duration RESERVATION_TTL = Duration.ofMinutes(15);

    private final InventoryItemRepository itemRepository;
    private final InventoryBatchRepository batchRepository;
    private final StockReservationRepository reservationRepository;
    private final StockMovementRepository movementRepository;
    private final StockTransferRepository transferRepository;
    private final InventoryOutboxEventRepository outboxRepository;
    private final StringRedisTemplate redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public InventoryService(
            InventoryItemRepository itemRepository,
            InventoryBatchRepository batchRepository,
            StockReservationRepository reservationRepository,
            StockMovementRepository movementRepository,
            StockTransferRepository transferRepository,
            InventoryOutboxEventRepository outboxRepository,
            ObjectProvider<StringRedisTemplate> redisProvider,
            ObjectProvider<KafkaTemplate<String, Object>> kafkaProvider,
            ObjectMapper objectMapper
    ) {
        this.itemRepository = itemRepository;
        this.batchRepository = batchRepository;
        this.reservationRepository = reservationRepository;
        this.movementRepository = movementRepository;
        this.transferRepository = transferRepository;
        this.outboxRepository = outboxRepository;
        this.redisTemplate = redisProvider.getIfAvailable();
        this.kafkaTemplate = kafkaProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<InventoryItemResponse> listInventory(UUID locationId, String q, int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return itemRepository.search(locationId, q, pageable).map(this::toItemResponse);
    }

    @Transactional
    public InventoryItemResponse stockIn(StockInRequest req) {
        String normalizedSku = req.sku().trim().toUpperCase();
        InventoryItemEntity item = itemRepository.findByLocationIdAndSkuForUpdate(req.locationId(), normalizedSku)
                .orElseGet(() -> {
                    InventoryItemEntity fresh = new InventoryItemEntity();
                    fresh.setLocationId(req.locationId());
                    fresh.setLocationType(req.locationType() != null ? req.locationType().toUpperCase() : "STORE");
                    fresh.setVariantId(req.variantId());
                    fresh.setSku(normalizedSku);
                    fresh.setProductName(req.productName() != null ? req.productName() : normalizedSku);
                    return itemRepository.saveAndFlush(fresh);
                });

        if (req.variantId() != null && item.getVariantId() == null) {
            item.setVariantId(req.variantId());
        }
        if (req.productName() != null && !req.productName().isBlank()) {
            item.setProductName(req.productName().trim());
        }
        if (req.reorderPoint() != null) {
            item.setReorderPoint(req.reorderPoint());
        }
        if (req.allowNegativeStock() != null) {
            item.setAllowNegativeStock(req.allowNegativeStock());
        }

        // Weighted Average Cost (WAC) valuation recalculation
        BigDecimal currentOnHand = item.getOnHandQty().max(BigDecimal.ZERO);
        BigDecimal totalQty = currentOnHand.add(req.quantity());
        if (totalQty.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal currentVal = currentOnHand.multiply(item.getAvgUnitCost());
            BigDecimal incomingVal = req.quantity().multiply(req.unitCost());
            item.setAvgUnitCost(currentVal.add(incomingVal).divide(totalQty, 4, RoundingMode.HALF_UP));
        }

        item.setOnHandQty(item.getOnHandQty().add(req.quantity()));
        item = itemRepository.save(item);

        if (req.batchNumber() != null && !req.batchNumber().isBlank()) {
            InventoryBatchEntity batch = new InventoryBatchEntity();
            batch.setInventoryItemId(item.getId());
            batch.setBatchNumber(req.batchNumber().trim());
            batch.setSerialNumber(req.serialNumber());
            batch.setManufacturedDate(req.manufacturedDate());
            batch.setExpiryDate(req.expiryDate());
            batch.setQuantity(req.quantity());
            batch.setUnitCost(req.unitCost());
            batchRepository.save(batch);
        }

        recordMovement(item, "STOCK_IN", req.quantity(), req.unitCost(),
                req.referenceType() != null ? req.referenceType() : "MANUAL",
                req.referenceId(), req.notes());
        cacheStock(item);
        publishInventoryEvent("StockInEvent", item, Map.of(
                "sku", item.getSku(),
                "locationId", item.getLocationId(),
                "onHandQty", item.getOnHandQty(),
                "availableQty", item.getAvailableQty()
        ));
        return toItemResponse(item);
    }

    @Transactional
    public InventoryItemResponse stockOut(StockOutRequest req) {
        String normalizedSku = req.sku().trim().toUpperCase();
        InventoryItemEntity item = itemRepository.findByLocationIdAndSkuForUpdate(req.locationId(), normalizedSku)
                .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", normalizedSku));

        ensureSufficientStock(item, req.quantity());
        item.setOnHandQty(item.getOnHandQty().subtract(req.quantity()));
        item = itemRepository.save(item);

        recordMovement(item, "STOCK_OUT", req.quantity().negate(), item.getAvgUnitCost(),
                req.referenceType() != null ? req.referenceType() : "MANUAL",
                req.referenceId(), req.notes());
        cacheStock(item);
        emitLowStockIfNeeded(item);
        return toItemResponse(item);
    }

    @Transactional
    public InventoryItemResponse adjustStock(StockAdjustRequest req) {
        String normalizedSku = req.sku().trim().toUpperCase();
        InventoryItemEntity item = itemRepository.findByLocationIdAndSkuForUpdate(req.locationId(), normalizedSku)
                .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", normalizedSku));

        if (req.deltaQty().compareTo(BigDecimal.ZERO) < 0) {
            ensureSufficientStock(item, req.deltaQty().abs());
        }
        item.setOnHandQty(item.getOnHandQty().add(req.deltaQty()));
        item = itemRepository.save(item);

        recordMovement(item, "ADJUSTMENT", req.deltaQty(), item.getAvgUnitCost(),
                "ADJUSTMENT", null, req.notes());
        cacheStock(item);
        emitLowStockIfNeeded(item);
        return toItemResponse(item);
    }

    @Transactional
    public ReservationResponse reserveStock(ReserveStockRequest req, String headerIdempotencyKey) {
        String idemKey = (headerIdempotencyKey != null && !headerIdempotencyKey.isBlank())
                ? headerIdempotencyKey.trim()
                : (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                    ? req.idempotencyKey().trim()
                    : req.orderId().toString());

        List<StockReservationEntity> existing = reservationRepository.findAllByIdempotencyKey(idemKey);
        if (!existing.isEmpty()) {
            StockReservationEntity first = existing.get(0);
            return new ReservationResponse(
                    first.getOrderId(),
                    first.getIdempotencyKey(),
                    first.getStatus().name(),
                    first.getExpiresAt(),
                    existing.size()
            );
        }

        // Lock rows in deterministic order to avoid deadlocks under parallel checkouts
        List<ReservationItemRequest> sortedItems = req.items().stream()
                .sorted(Comparator.comparing(i -> i.sku() != null ? i.sku().toUpperCase() : String.valueOf(i.variantId())))
                .toList();

        Instant expiresAt = Instant.now().plus(RESERVATION_TTL);
        for (ReservationItemRequest line : sortedItems) {
            InventoryItemEntity item = lockItem(req.locationId(), line.sku(), line.variantId());
            ensureSufficientStock(item, line.quantity());

            item.setReservedQty(item.getReservedQty().add(line.quantity()));
            itemRepository.save(item);

            StockReservationEntity reservation = new StockReservationEntity();
            reservation.setInventoryItemId(item.getId());
            reservation.setOrderId(req.orderId());
            reservation.setIdempotencyKey(idemKey);
            reservation.setReservedQty(line.quantity());
            reservation.setStatus(StockReservationEntity.ReservationStatus.ACTIVE);
            reservation.setExpiresAt(expiresAt);
            reservationRepository.save(reservation);

            recordMovement(item, "RESERVE", line.quantity().negate(), item.getAvgUnitCost(),
                    "ORDER", req.orderId(), "Reserved for order " + req.orderId());
            cacheStock(item);
        }

        return new ReservationResponse(req.orderId(), idemKey, "ACTIVE", expiresAt, sortedItems.size());
    }

    @Transactional
    public ReservationResponse releaseOrderReservations(UUID orderId) {
        List<StockReservationEntity> active = reservationRepository
                .findAllByOrderIdAndStatus(orderId, StockReservationEntity.ReservationStatus.ACTIVE);
        for (StockReservationEntity res : active) {
            InventoryItemEntity item = itemRepository.findByIdForUpdate(res.getInventoryItemId())
                    .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", res.getInventoryItemId()));
            item.setReservedQty(item.getReservedQty().subtract(res.getReservedQty()).max(BigDecimal.ZERO));
            itemRepository.save(item);

            res.setStatus(StockReservationEntity.ReservationStatus.RELEASED);
            reservationRepository.save(res);

            recordMovement(item, "RELEASE", res.getReservedQty(), item.getAvgUnitCost(),
                    "ORDER", orderId, "Released reservation for order " + orderId);
            cacheStock(item);
        }
        return new ReservationResponse(orderId, orderId.toString(), "RELEASED", Instant.now(), active.size());
    }

    @Transactional
    public ReservationResponse commitOrderReservations(UUID orderId) {
        List<StockReservationEntity> active = reservationRepository
                .findAllByOrderIdAndStatus(orderId, StockReservationEntity.ReservationStatus.ACTIVE);
        for (StockReservationEntity res : active) {
            InventoryItemEntity item = itemRepository.findByIdForUpdate(res.getInventoryItemId())
                    .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", res.getInventoryItemId()));
            item.setReservedQty(item.getReservedQty().subtract(res.getReservedQty()).max(BigDecimal.ZERO));
            item.setOnHandQty(item.getOnHandQty().subtract(res.getReservedQty()));
            itemRepository.save(item);

            res.setStatus(StockReservationEntity.ReservationStatus.COMMITTED);
            reservationRepository.save(res);

            recordMovement(item, "STOCK_OUT", res.getReservedQty().negate(), item.getAvgUnitCost(),
                    "ORDER", orderId, "Committed sale for order " + orderId);
            cacheStock(item);
            emitLowStockIfNeeded(item);
        }
        return new ReservationResponse(orderId, orderId.toString(), "COMMITTED", Instant.now(), active.size());
    }

    @Transactional
    public TransferResponse createTransfer(CreateTransferRequest req) {
        if (req.fromLocationId().equals(req.toLocationId())) {
            throw new BadRequestException("SAME_LOCATION_TRANSFER", "Source and destination locations must differ.");
        }
        String sku = req.sku().trim().toUpperCase();
        InventoryItemEntity source = itemRepository.findByLocationIdAndSkuForUpdate(req.fromLocationId(), sku)
                .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", sku));
        ensureSufficientStock(source, req.quantity());

        source.setOnHandQty(source.getOnHandQty().subtract(req.quantity()));
        itemRepository.save(source);

        StockTransferEntity transfer = new StockTransferEntity();
        transfer.setTransferNumber("TRF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        transfer.setFromLocationId(req.fromLocationId());
        transfer.setFromLocationType(req.fromLocationType() != null ? req.fromLocationType() : source.getLocationType());
        transfer.setToLocationId(req.toLocationId());
        transfer.setToLocationType(req.toLocationType() != null ? req.toLocationType() : "STORE");
        transfer.setVariantId(req.variantId() != null ? req.variantId() : source.getVariantId());
        transfer.setSku(sku);
        transfer.setQuantity(req.quantity());
        transfer.setUnitCost(source.getAvgUnitCost());
        transfer.setStatus("IN_TRANSIT");
        transfer = transferRepository.save(transfer);

        recordMovement(source, "TRANSFER_OUT", req.quantity().negate(), source.getAvgUnitCost(),
                "TRANSFER", transfer.getId(), "Dispatched transfer " + transfer.getTransferNumber());
        cacheStock(source);
        emitLowStockIfNeeded(source);
        return toTransferResponse(transfer);
    }

    @Transactional
    public TransferResponse receiveTransfer(UUID transferId) {
        StockTransferEntity transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> ResourceNotFoundException.of("StockTransfer", transferId));
        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new ConflictException("TRANSFER_ALREADY_PROCESSED", "Transfer is already in state: " + transfer.getStatus());
        }

        stockIn(new StockInRequest(
                transfer.getToLocationId(),
                transfer.getToLocationType(),
                transfer.getVariantId(),
                transfer.getSku(),
                null,
                transfer.getQuantity(),
                transfer.getUnitCost(),
                null,
                null,
                null,
                null,
                null,
                null,
                "TRANSFER",
                transfer.getId(),
                "Received transfer " + transfer.getTransferNumber()
        ));

        transfer.setStatus("RECEIVED");
        transfer.setReceivedAt(Instant.now());
        transfer = transferRepository.save(transfer);
        return toTransferResponse(transfer);
    }

    @Transactional(readOnly = true)
    public Page<TransferResponse> listTransfers(int page, int size) {
        Pageable pageable = SortValidator.toSafePageable(page, size, null, Set.of("createdAt"), Sort.by("createdAt").descending());
        return transferRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toTransferResponse);
    }

    @Transactional
    public InventoryItemResponse reconcileStock(ReconcileStockRequest req) {
        String sku = req.sku().trim().toUpperCase();
        InventoryItemEntity item = itemRepository.findByLocationIdAndSkuForUpdate(req.locationId(), sku)
                .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", sku));
        BigDecimal delta = req.physicalCount().subtract(item.getOnHandQty());
        item.setOnHandQty(req.physicalCount());
        item = itemRepository.save(item);

        recordMovement(item, "RECONCILIATION", delta, item.getAvgUnitCost(),
                "RECONCILIATION", null, req.notes() != null ? req.notes() : "Cycle count reconciliation");
        cacheStock(item);
        emitLowStockIfNeeded(item);
        return toItemResponse(item);
    }

    @Transactional(readOnly = true)
    public List<StockAlertResponse> getAlerts() {
        return itemRepository.findLowStockItems().stream()
                .map(i -> {
                    BigDecimal avail = i.getAvailableQty();
                    String severity = avail.compareTo(BigDecimal.ZERO) <= 0 ? "OUT_OF_STOCK" : "LOW_STOCK";
                    return new StockAlertResponse(i.getId(), i.getLocationId(), i.getSku(), i.getProductName(), avail, i.getReorderPoint(), severity);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public InventoryValuationResponse getValuation(UUID locationId) {
        List<InventoryItemEntity> items = locationId != null
                ? itemRepository.findAllByLocationId(locationId)
                : itemRepository.findAll();

        BigDecimal totalValue = BigDecimal.ZERO;
        BigDecimal totalUnits = BigDecimal.ZERO;
        List<ValuationLine> lines = new ArrayList<>();
        for (InventoryItemEntity i : items) {
            BigDecimal lineVal = i.getOnHandQty().multiply(i.getAvgUnitCost()).setScale(4, RoundingMode.HALF_UP);
            totalValue = totalValue.add(lineVal);
            totalUnits = totalUnits.add(i.getOnHandQty());
            lines.add(new ValuationLine(i.getLocationId(), i.getSku(), i.getProductName(), i.getOnHandQty(), i.getAvgUnitCost(), lineVal));
        }
        return new InventoryValuationResponse(totalValue.setScale(2, RoundingMode.HALF_UP), totalUnits, lines);
    }

    @Transactional(readOnly = true)
    public List<ForecastLine> getForecast(UUID locationId) {
        List<InventoryItemEntity> items = locationId != null
                ? itemRepository.findAllByLocationId(locationId)
                : itemRepository.findAll();
        Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);

        List<ForecastLine> result = new ArrayList<>();
        for (InventoryItemEntity i : items) {
            BigDecimal totalOut = movementRepository.findAllByInventoryItemIdAndCreatedAtAfter(i.getId(), thirtyDaysAgo)
                    .stream()
                    .filter(m -> "STOCK_OUT".equals(m.getMovementType()) || "TRANSFER_OUT".equals(m.getMovementType()))
                    .map(m -> m.getDeltaQty().abs())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal avgDaily = totalOut.divide(BigDecimal.valueOf(30), 3, RoundingMode.HALF_UP);
            BigDecimal avail = i.getAvailableQty();
            BigDecimal daysOfSupply = avgDaily.compareTo(BigDecimal.ZERO) > 0
                    ? avail.divide(avgDaily, 1, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(999);
            BigDecimal target14Days = avgDaily.multiply(BigDecimal.valueOf(14));
            BigDecimal recommended = target14Days.max(BigDecimal.valueOf(i.getReorderPoint())).subtract(avail).max(BigDecimal.ZERO);

            result.add(new ForecastLine(i.getLocationId(), i.getSku(), i.getProductName(), avail, avgDaily, daysOfSupply, recommended));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Page<StockMovementResponse> listMovements(UUID locationId, int page, int size) {
        Pageable pageable = SortValidator.toSafePageable(page, size, null, Set.of("createdAt"), Sort.by("createdAt").descending());
        Page<StockMovementEntity> movements = locationId != null
                ? movementRepository.findAllByLocationIdOrderByCreatedAtDesc(locationId, pageable)
                : movementRepository.findAllByOrderByCreatedAtDesc(pageable);
        return movements.map(m -> new StockMovementResponse(
                m.getId(), m.getLocationId(), m.getSku(), m.getMovementType(),
                m.getDeltaQty(), m.getBalanceAfter(), m.getUnitCost(),
                m.getReferenceType(), m.getReferenceId(), m.getNotes(), m.getActorId(), m.getCreatedAt()
        ));
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void expireStaleReservations() {
        List<StockReservationEntity> expired = reservationRepository
                .findAllByStatusAndExpiresAtBefore(StockReservationEntity.ReservationStatus.ACTIVE, Instant.now());
        for (StockReservationEntity res : expired) {
            itemRepository.findByIdForUpdate(res.getInventoryItemId()).ifPresent(item -> {
                item.setReservedQty(item.getReservedQty().subtract(res.getReservedQty()).max(BigDecimal.ZERO));
                itemRepository.save(item);
                recordMovement(item, "RELEASE", res.getReservedQty(), item.getAvgUnitCost(),
                        "EXPIRY", res.getOrderId(), "Reservation expired automatically");
            });
            res.setStatus(StockReservationEntity.ReservationStatus.EXPIRED);
            reservationRepository.save(res);
        }
    }

    private InventoryItemEntity lockItem(UUID locationId, String sku, UUID variantId) {
        if (sku != null && !sku.isBlank()) {
            return itemRepository.findByLocationIdAndSkuForUpdate(locationId, sku.trim())
                    .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", sku));
        }
        if (variantId != null) {
            return itemRepository.findByLocationIdAndVariantIdForUpdate(locationId, variantId)
                    .orElseThrow(() -> ResourceNotFoundException.of("InventoryItem", variantId));
        }
        throw new BadRequestException("ITEM_IDENTIFIER_REQUIRED", "Either sku or variantId must be specified.");
    }

    private void ensureSufficientStock(InventoryItemEntity item, BigDecimal required) {
        if (item.isAllowNegativeStock()) {
            return;
        }
        BigDecimal available = item.getAvailableQty();
        if (available.compareTo(required) < 0) {
            throw new ConflictException(
                    "INSUFFICIENT_STOCK",
                    "SKU '" + item.getSku() + "' has " + available + " available, requested " + required + "."
            );
        }
    }

    private void recordMovement(
            InventoryItemEntity item,
            String type,
            BigDecimal delta,
            BigDecimal unitCost,
            String refType,
            UUID refId,
            String notes
    ) {
        StockMovementEntity mv = new StockMovementEntity();
        mv.setInventoryItemId(item.getId());
        mv.setLocationId(item.getLocationId());
        mv.setSku(item.getSku());
        mv.setMovementType(type);
        mv.setDeltaQty(delta);
        mv.setBalanceAfter(item.getAvailableQty());
        mv.setUnitCost(unitCost != null ? unitCost : BigDecimal.ZERO);
        mv.setReferenceType(refType);
        mv.setReferenceId(refId);
        mv.setNotes(notes);
        mv.setActorId(UserContextHolder.get().map(UserContext::userId).orElse(null));
        movementRepository.save(mv);
    }

    private void emitLowStockIfNeeded(InventoryItemEntity item) {
        if (item.getAvailableQty().compareTo(BigDecimal.valueOf(item.getReorderPoint())) <= 0) {
            publishInventoryEvent("LowStockAlertEvent", item, Map.of(
                    "sku", item.getSku(),
                    "locationId", item.getLocationId(),
                    "availableQty", item.getAvailableQty(),
                    "reorderPoint", item.getReorderPoint(),
                    "severity", item.getAvailableQty().compareTo(BigDecimal.ZERO) <= 0 ? "OUT_OF_STOCK" : "LOW_STOCK"
            ));
        }
    }

    private void publishInventoryEvent(String eventType, InventoryItemEntity item, Map<String, Object> payload) {
        try {
            UUID actorId = UserContextHolder.get().map(UserContext::userId).orElse(null);
            DomainEvent<Map<String, Object>> event = DomainEvent.of(
                    eventType, "inventory-management-service", item.getLocationId(), actorId, payload);
            String json = objectMapper.writeValueAsString(event);

            InventoryOutboxEventEntity outbox = new InventoryOutboxEventEntity();
            outbox.setAggregateType("InventoryItem");
            outbox.setAggregateId(item.getId());
            outbox.setEventType(eventType);
            outbox.setTopic(INVENTORY_TOPIC);
            outbox.setPartitionKey(item.getLocationId().toString());
            outbox.setPayload(json);
            if (kafkaTemplate != null) {
                try {
                    kafkaTemplate.send(INVENTORY_TOPIC, item.getLocationId().toString(), json);
                    outbox.setStatus(OutboxStatus.PUBLISHED);
                    outbox.setPublishedAt(Instant.now());
                } catch (Exception ex) {
                    log.debug("Kafka unavailable, outbox stays PENDING: {}", ex.getMessage());
                }
            }
            outboxRepository.save(outbox);
        } catch (Exception ex) {
            log.warn("Could not publish inventory event {}: {}", eventType, ex.getMessage());
        }
    }

    private void cacheStock(InventoryItemEntity item) {
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(
                        "inv:" + item.getLocationId() + ":" + item.getSku(),
                        item.getAvailableQty().toPlainString(),
                        Duration.ofMinutes(5)
                );
            } catch (Exception ignored) {
            }
        }
    }

    private InventoryItemResponse toItemResponse(InventoryItemEntity i) {
        return new InventoryItemResponse(
                i.getId(), i.getLocationId(), i.getLocationType(), i.getVariantId(),
                i.getSku(), i.getProductName(), i.getOnHandQty(), i.getReservedQty(),
                i.getAvailableQty(), i.getAvgUnitCost(), i.getReorderPoint(), i.isAllowNegativeStock()
        );
    }

    private TransferResponse toTransferResponse(StockTransferEntity t) {
        return new TransferResponse(
                t.getId(), t.getTransferNumber(), t.getFromLocationId(), t.getToLocationId(),
                t.getSku(), t.getQuantity(), t.getUnitCost(), t.getStatus(), t.getDispatchedAt(), t.getReceivedAt()
        );
    }
}
