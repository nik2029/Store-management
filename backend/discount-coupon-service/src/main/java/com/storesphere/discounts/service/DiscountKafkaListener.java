package com.storesphere.discounts.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.discounts.entity.DiscountProcessedEventEntity;
import com.storesphere.discounts.repository.DiscountProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class DiscountKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(DiscountKafkaListener.class);
    private static final String GROUP = "discount-coupon-group";

    private final DiscountService discountService;
    private final DiscountProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public DiscountKafkaListener(
            DiscountService discountService,
            DiscountProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.discountService = discountService;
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
            UUID orderId = UUID.fromString(root.path("payload").path("orderId").asText());
            if ("OrderConfirmedEvent".equals(eventType)) {
                discountService.finalizeOrderRedemptions(orderId);
            } else if ("OrderCancelledEvent".equals(eventType)) {
                discountService.releaseOrderRedemptions(orderId);
            }

            DiscountProcessedEventEntity processed = new DiscountProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing order event in discount service: {}", ex.getMessage());
        }
    }
}
