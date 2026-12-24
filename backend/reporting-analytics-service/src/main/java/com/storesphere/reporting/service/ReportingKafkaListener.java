package com.storesphere.reporting.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.reporting.dto.ReportingDtos.IngestSaleProjectionRequest;
import com.storesphere.reporting.entity.ReportingProcessedEventEntity;
import com.storesphere.reporting.repository.ReportingProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Component
public class ReportingKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(ReportingKafkaListener.class);
    private static final String GROUP = "reporting-analytics-group";

    private final ReportingService reportingService;
    private final ReportingProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public ReportingKafkaListener(
            ReportingService reportingService,
            ReportingProcessedEventRepository processedEventRepository,
            ObjectMapper objectMapper
    ) {
        this.reportingService = reportingService;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = {
                    "storesphere.order.events.v1",
                    "storesphere.payment.events.v1",
                    "storesphere.inventory.events.v1",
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
            JsonNode payload = root.path("payload");

            if ("OrderConfirmedEvent".equals(eventType)) {
                UUID storeId = UUID.fromString(payload.path("storeId").asText());
                reportingService.ingestSale(new IngestSaleProjectionRequest(
                        LocalDate.now(),
                        storeId,
                        "Store " + storeId.toString().substring(0, 6),
                        1,
                        new BigDecimal(payload.path("grandTotal").asText("0")),
                        new BigDecimal(payload.path("discountAmount").asText("0")),
                        new BigDecimal(payload.path("cgstAmount").asText("0")),
                        new BigDecimal(payload.path("sgstAmount").asText("0")),
                        new BigDecimal(payload.path("igstAmount").asText("0")),
                        BigDecimal.ZERO,
                        null, null, null
                ));
                for (JsonNode item : payload.path("items")) {
                    BigDecimal qty = new BigDecimal(item.path("quantity").asText("0"));
                    BigDecimal price = new BigDecimal(item.path("unitPrice").asText("0"));
                    reportingService.recordProductSale(
                            item.path("sku").asText(),
                            item.path("productName").asText("Product"),
                            qty,
                            qty.multiply(price)
                    );
                }
            } else if ("PaymentConfirmedEvent".equals(eventType) || "PaymentRefundedEvent".equals(eventType)) {
                reportingService.recordPaymentSummary(
                        payload.path("gateway").asText("RAZORPAY"),
                        payload.path("method").asText("UPI"),
                        "PaymentConfirmedEvent".equals(eventType) ? new BigDecimal(payload.path("amount").asText("0")) : BigDecimal.ZERO,
                        "PaymentRefundedEvent".equals(eventType) ? new BigDecimal(payload.path("refundedAmount").asText("0")) : BigDecimal.ZERO
                );
            } else if ("StockInEvent".equals(eventType) || "LowStockAlertEvent".equals(eventType)) {
                reportingService.recordInventorySnapshot(
                        UUID.fromString(payload.path("locationId").asText()),
                        payload.path("sku").asText(),
                        new BigDecimal(payload.path("availableQty").asText("0")),
                        BigDecimal.ZERO,
                        eventType.contains("LowStock")
                );
            } else if ("GoodsReceivedEvent".equals(eventType)) {
                reportingService.recordPurchaseSummary(
                        UUID.fromString(payload.path("supplierId").asText()),
                        new BigDecimal(payload.path("receivedTotalAmount").asText("0"))
                );
            }

            ReportingProcessedEventEntity processed = new ReportingProcessedEventEntity();
            processed.setEventId(eventId);
            processed.setConsumerGroup(GROUP);
            processedEventRepository.save(processed);
        } catch (Exception ex) {
            log.error("Failed projecting event in reporting service: {}", ex.getMessage());
        }
    }
}
