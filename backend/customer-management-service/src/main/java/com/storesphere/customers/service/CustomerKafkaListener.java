package com.storesphere.customers.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.customers.entity.CustomerProcessedEventEntity;
import com.storesphere.customers.repository.CustomerProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class CustomerKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(CustomerKafkaListener.class);
    private static final String GROUP = "customer-management-group";

    private final CustomerService customerService;
    private final CustomerProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public CustomerKafkaListener(
            CustomerService customerService,
            CustomerProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.customerService = customerService;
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
            if ("OrderConfirmedEvent".equals(eventType) && payload.hasNonNull("customerId")) {
                UUID customerId = UUID.fromString(payload.path("customerId").asText());
                UUID orderId = UUID.fromString(payload.path("orderId").asText());
                String orderNumber = payload.path("orderNumber").asText("ORD");
                BigDecimal grandTotal = new BigDecimal(payload.path("grandTotal").asText("0"));
                customerService.recordConfirmedOrder(customerId, orderId, orderNumber, grandTotal);
            }

            CustomerProcessedEventEntity processed = new CustomerProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing order event in customer service: {}", ex.getMessage());
        }
    }
}
