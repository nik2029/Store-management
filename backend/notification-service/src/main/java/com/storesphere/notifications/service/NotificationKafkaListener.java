package com.storesphere.notifications.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.notifications.dto.NotificationDtos.DispatchNotificationRequest;
import com.storesphere.notifications.entity.NotificationProcessedEventEntity;
import com.storesphere.notifications.repository.NotificationProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class NotificationKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaListener.class);
    private static final String GROUP = "notification-service-group";

    private final NotificationService notificationService;
    private final NotificationProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public NotificationKafkaListener(
            NotificationService notificationService,
            NotificationProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.notificationService = notificationService;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = {
                    "storesphere.inventory.events.v1",
                    "storesphere.order.events.v1",
                    "storesphere.payment.events.v1",
                    "storesphere.purchase.events.v1"
            },
            groupId = GROUP,
            autoStartup = "${spring.kafka.listener.auto-startup:false}"
    )
    @Transactional
    public void onDomainEvent(String rawMessage) {
        try {
            JsonNode root = objectMapper.readTree(rawMessage);
            UUID eventId = UUID.fromString(root.path("eventId").asText());
            if (processedEventRepository.existsById(eventId)) return;

            String eventType = root.path("eventType").asText();
            UUID storeId = root.hasNonNull("storeId") ? UUID.fromString(root.path("storeId").asText()) : null;
            JsonNode payload = root.path("payload");

            String category = "ORDER";
            String severity = "INFO";
            String title = eventType;
            String message = eventType + " processed";

            if (eventType.contains("LowStock")) {
                category = "LOW_STOCK";
                severity = payload.path("severity").asText("WARNING");
                title = "Low Stock Alert: " + payload.path("sku").asText();
                message = "SKU " + payload.path("sku").asText() + " available qty is " + payload.path("availableQty").asText();
            } else if (eventType.contains("Payment")) {
                category = "PAYMENT";
                severity = eventType.contains("Failed") ? "CRITICAL" : "SUCCESS";
                title = "Payment Update: " + payload.path("transactionRef").asText();
                message = "Status: " + payload.path("status").asText() + " Amount: " + payload.path("amount").asText();
            } else if (eventType.contains("Purchase") || eventType.contains("GoodsReceived")) {
                category = "PURCHASE";
                title = "Procurement Update";
                message = eventType + " for PO " + payload.path("poNumber").asText(payload.path("grnNumber").asText());
            } else if (eventType.contains("Order")) {
                category = "ORDER";
                severity = eventType.contains("Cancelled") ? "WARNING" : "SUCCESS";
                title = "Order Update: " + payload.path("orderNumber").asText();
                message = "Order status: " + payload.path("status").asText();
            }

            notificationService.dispatch(new DispatchNotificationRequest(
                    null, storeId, title, message, category, severity, "WEBSOCKET"
            ));

            NotificationProcessedEventEntity processed = new NotificationProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing domain event in notification service: {}", ex.getMessage());
        }
    }
}
