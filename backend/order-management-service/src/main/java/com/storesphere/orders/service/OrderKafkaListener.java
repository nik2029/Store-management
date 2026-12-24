package com.storesphere.orders.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.orders.entity.OrderProcessedEventEntity;
import com.storesphere.orders.repository.OrderProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class OrderKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(OrderKafkaListener.class);
    private static final String GROUP = "order-management-group";

    private final OrderService orderService;
    private final OrderProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public OrderKafkaListener(
            OrderService orderService,
            OrderProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.orderService = orderService;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "storesphere.payment.events.v1", groupId = GROUP, autoStartup = "${spring.kafka.listener.auto-startup:false}")
    @Transactional
    public void onPaymentEvent(String rawMessage) {
        try {
            JsonNode root = objectMapper.readTree(rawMessage);
            UUID eventId = UUID.fromString(root.path("eventId").asText());
            if (processedEventRepository.existsById(eventId)) return;

            String eventType = root.path("eventType").asText();
            UUID orderId = UUID.fromString(root.path("payload").path("orderId").asText());
            if ("PaymentConfirmedEvent".equals(eventType)) {
                orderService.handlePaymentResult(orderId, true);
            } else if ("PaymentFailedEvent".equals(eventType)) {
                orderService.handlePaymentResult(orderId, false);
            }

            OrderProcessedEventEntity processed = new OrderProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing payment event in order service: {}", ex.getMessage());
        }
    }
}
