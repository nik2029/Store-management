package com.storesphere.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.inventory.dto.InventoryDtos.StockInRequest;
import com.storesphere.inventory.entity.InventoryProcessedEventEntity;
import com.storesphere.inventory.repository.InventoryProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class InventoryKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(InventoryKafkaListener.class);
    private static final String GROUP = "inventory-management-group";

    private final InventoryService inventoryService;
    private final InventoryProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public InventoryKafkaListener(
            InventoryService inventoryService,
            InventoryProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.inventoryService = inventoryService;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "storesphere.order.events.v1", groupId = GROUP, autoStartup = "${spring.kafka.listener.auto-startup:false}")
    @Transactional
    public void onOrderEvent(String rawMessage) {
        try {
            JsonNode root = objectMapper.readTree(rawMessage);
            UUID eventId = UUID.fromString(root.path("eventId").asText());
            if (processedEventRepository.existsById(eventId)) return;

            String eventType = root.path("eventType").asText();
            JsonNode payload = root.path("payload");
            if ("OrderConfirmedEvent".equals(eventType)) {
                inventoryService.commitOrderReservations(UUID.fromString(payload.path("orderId").asText()));
            } else if ("OrderCancelledEvent".equals(eventType)) {
                inventoryService.releaseOrderReservations(UUID.fromString(payload.path("orderId").asText()));
            }

            InventoryProcessedEventEntity processed = new InventoryProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing order event in inventory service: {}", ex.getMessage());
        }
    }

    @KafkaListener(topics = "storesphere.purchase.events.v1", groupId = GROUP, autoStartup = "${spring.kafka.listener.auto-startup:false}")
    @Transactional
    public void onPurchaseEvent(String rawMessage) {
        try {
            JsonNode root = objectMapper.readTree(rawMessage);
            UUID eventId = UUID.fromString(root.path("eventId").asText());
            if (processedEventRepository.existsById(eventId)) return;

            String eventType = root.path("eventType").asText();
            JsonNode payload = root.path("payload");
            if ("GoodsReceivedEvent".equals(eventType)) {
                UUID locationId = UUID.fromString(payload.path("destinationId").asText());
                for (JsonNode item : payload.path("items")) {
                    inventoryService.stockIn(new StockInRequest(
                            locationId,
                            "STORE",
                            item.hasNonNull("variantId") ? UUID.fromString(item.path("variantId").asText()) : null,
                            item.path("sku").asText(),
                            item.path("productName").asText(""),
                            new BigDecimal(item.path("receivedQty").asText("0")),
                            new BigDecimal(item.path("unitCost").asText("0")),
                            null, null, null, null, null, null,
                            "GRN",
                            UUID.fromString(payload.path("grnId").asText()),
                            "Auto stock-in from GRN"
                    ));
                }
            }

            InventoryProcessedEventEntity processed = new InventoryProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing purchase event in inventory service: {}", ex.getMessage());
        }
    }
}
