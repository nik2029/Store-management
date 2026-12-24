package com.storesphere.invoices.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.invoices.dto.InvoiceDtos.CreateInvoiceRequest;
import com.storesphere.invoices.dto.InvoiceDtos.InvoiceLineRequest;
import com.storesphere.invoices.entity.InvoiceProcessedEventEntity;
import com.storesphere.invoices.repository.InvoiceProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class InvoiceKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(InvoiceKafkaListener.class);
    private static final String GROUP = "invoice-billing-group";

    private final InvoiceService invoiceService;
    private final InvoiceProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public InvoiceKafkaListener(
            InvoiceService invoiceService,
            InvoiceProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.invoiceService = invoiceService;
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
                List<InvoiceLineRequest> lines = new ArrayList<>();
                for (JsonNode item : payload.path("items")) {
                    lines.add(new InvoiceLineRequest(
                            item.path("sku").asText(),
                            item.path("productName").asText("Product"),
                            item.path("hsnCode").asText("9999"),
                            new BigDecimal(item.path("quantity").asText("1")),
                            new BigDecimal(item.path("unitPrice").asText("0")),
                            false,
                            new BigDecimal(item.path("gstRate").asText("18.00"))
                    ));
                }
                if (!lines.isEmpty()) {
                    invoiceService.generateInvoice(new CreateInvoiceRequest(
                            UUID.fromString(payload.path("orderId").asText()),
                            payload.path("orderNumber").asText("ORD"),
                            UUID.fromString(payload.path("storeId").asText()),
                            "StoreSphere Store",
                            "27AABCS1429B1Z5",
                            payload.path("storeStateCode").asText("27"),
                            payload.hasNonNull("customerId") ? UUID.fromString(payload.path("customerId").asText()) : null,
                            payload.path("customerName").asText("Walk-in Customer"),
                            null,
                            null,
                            payload.path("customerStateCode").asText("27"),
                            new BigDecimal(payload.path("discountAmount").asText("0")),
                            lines
                    ));
                }
            }

            InvoiceProcessedEventEntity processed = new InvoiceProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed processing order event in invoice service: {}", ex.getMessage());
        }
    }
}
