package com.storesphere.audit.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.audit.dto.AuditDtos.RecordAuditRequest;
import com.storesphere.audit.entity.AuditProcessedEventEntity;
import com.storesphere.audit.repository.AuditProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class AuditKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(AuditKafkaListener.class);
    private static final String GROUP = "audit-log-group";

    private final AuditLogService auditLogService;
    private final AuditProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public AuditKafkaListener(
            AuditLogService auditLogService,
            AuditProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.auditLogService = auditLogService;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = {
                    "storesphere.audit.events.v1",
                    "storesphere.auth.events.v1",
                    "storesphere.store.events.v1",
                    "storesphere.inventory.events.v1",
                    "storesphere.purchase.events.v1",
                    "storesphere.order.events.v1",
                    "storesphere.payment.events.v1"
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

            String eventType = root.path("eventType").asText("DOMAIN_EVENT");
            UUID actorId = root.hasNonNull("actorId") ? UUID.fromString(root.path("actorId").asText()) : null;
            UUID storeId = root.hasNonNull("storeId") ? UUID.fromString(root.path("storeId").asText()) : null;
            String correlationId = root.path("correlationId").asText(null);
            String producer = root.path("producer").asText("storesphere");

            auditLogService.record(new RecordAuditRequest(
                    actorId,
                    root.path("payload").path("email").asText("system@storesphere.io"),
                    "SYSTEM",
                    eventType,
                    producer,
                    eventId.toString(),
                    storeId,
                    null,
                    null,
                    correlationId,
                    root.path("payload").toString()
            ));

            AuditProcessedEventEntity processed = new AuditProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed persisting audit event: {}", ex.getMessage());
        }
    }
}
