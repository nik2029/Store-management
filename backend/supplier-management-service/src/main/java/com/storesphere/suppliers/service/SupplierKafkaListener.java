package com.storesphere.suppliers.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.suppliers.dto.SupplierDtos.RecordPayableRequest;
import com.storesphere.suppliers.entity.SupplierProcessedEventEntity;
import com.storesphere.suppliers.repository.SupplierProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class SupplierKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(SupplierKafkaListener.class);
    private static final String GROUP = "supplier-management-group";

    private final SupplierService supplierService;
    private final SupplierProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public SupplierKafkaListener(
            SupplierService supplierService,
            SupplierProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.supplierService = supplierService;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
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
                UUID supplierId = UUID.fromString(payload.path("supplierId").asText());
                BigDecimal amount = new BigDecimal(payload.path("receivedTotalAmount").asText("0"));
                if (amount.compareTo(BigDecimal.ZERO) > 0) {
                    supplierService.recordPayable(supplierId, new RecordPayableRequest(
                            payload.path("grnNumber").asText("GRN"),
                            amount,
                            "Payable accrued from GRN"
                    ));
                }
            }

            SupplierProcessedEventEntity processed = new SupplierProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing purchase event in supplier service: {}", ex.getMessage());
        }
    }
}
