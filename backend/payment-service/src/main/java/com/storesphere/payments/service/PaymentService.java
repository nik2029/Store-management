package com.storesphere.payments.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.api.SortValidator;
import com.storesphere.common.event.DomainEvent;
import com.storesphere.common.exception.BusinessRuleException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.exception.UnauthorizedException;
import com.storesphere.common.persistence.OutboxStatus;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.payments.dto.PaymentDtos.*;
import com.storesphere.payments.entity.PaymentOutboxEventEntity;
import com.storesphere.payments.entity.PaymentRefundEntity;
import com.storesphere.payments.entity.PaymentTransactionEntity;
import com.storesphere.payments.entity.PaymentWebhookEventEntity;
import com.storesphere.payments.repository.PaymentOutboxEventRepository;
import com.storesphere.payments.repository.PaymentRefundRepository;
import com.storesphere.payments.repository.PaymentTransactionRepository;
import com.storesphere.payments.repository.PaymentWebhookEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "amount", "status", "gateway");
    private static final String PAYMENT_TOPIC = "storesphere.payment.events.v1";

    private final PaymentTransactionRepository paymentRepository;
    private final PaymentRefundRepository refundRepository;
    private final PaymentWebhookEventRepository webhookRepository;
    private final PaymentOutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${storesphere.payments.razorpay.key-id:rzp_test_local}")
    private String razorpayKeyId;

    @Value("${storesphere.payments.razorpay.key-secret:rzp_test_secret_local}")
    private String razorpayKeySecret;

    @Value("${storesphere.payments.razorpay.webhook-secret:rzp_webhook_secret_local}")
    private String razorpayWebhookSecret;

    @Value("${storesphere.payments.stripe.webhook-secret:whsec_test_local}")
    private String stripeWebhookSecret;

    public PaymentService(
            PaymentTransactionRepository paymentRepository,
            PaymentRefundRepository refundRepository,
            PaymentWebhookEventRepository webhookRepository,
            PaymentOutboxEventRepository outboxRepository,
            ObjectProvider<KafkaTemplate<String, Object>> kafkaProvider,
            ObjectMapper objectMapper
    ) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.webhookRepository = webhookRepository;
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> listPayments(int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("createdAt").descending());
        return paymentRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID id) {
        return toResponse(paymentRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Payment", id)));
    }

    @Transactional
    public PaymentResponse createIntent(CreatePaymentIntentRequest req, String headerIdemKey) {
        String idemKey = resolveIdempotencyKey(headerIdemKey, req.idempotencyKey(), "intent:" + req.orderId());
        var existingOpt = paymentRepository.findByIdempotencyKey(idemKey);
        if (existingOpt.isPresent()) {
            PaymentTransactionEntity existing = existingOpt.get();
            if (!existing.getOrderId().equals(req.orderId()) || existing.getAmount().compareTo(req.amount()) != 0) {
                throw new ConflictException("IDEMPOTENCY_CONFLICT",
                        "Idempotency-Key was already used for a different order or amount.");
            }
            return toResponse(existing);
        }

        String gateway = req.gateway().trim().toUpperCase();
        String gatewayOrderId = ("RAZORPAY".equals(gateway) ? "order_" : "pi_")
                + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        PaymentTransactionEntity tx = new PaymentTransactionEntity();
        tx.setTransactionRef("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        tx.setOrderId(req.orderId());
        tx.setOrderNumber(req.orderNumber());
        tx.setStoreId(req.storeId());
        tx.setGateway(gateway);
        tx.setMethod(req.method().trim().toUpperCase());
        tx.setGatewayOrderId(gatewayOrderId);
        tx.setIdempotencyKey(idemKey);
        tx.setAmount(req.amount());
        tx.setCurrency(req.currency() != null ? req.currency().trim().toUpperCase() : "INR");
        tx.setStatus("PENDING");
        return toResponse(paymentRepository.save(tx));
    }

    @Transactional
    public PaymentResponse verifyRazorpayPayment(VerifyPaymentRequest req) {
        PaymentTransactionEntity tx = paymentRepository.findByGatewayOrderId(req.gatewayOrderId())
                .orElseThrow(() -> ResourceNotFoundException.of("GatewayOrder", req.gatewayOrderId()));

        String expectedSig = hmacSha256Hex(req.gatewayOrderId() + "|" + req.gatewayPaymentId(), razorpayKeySecret);
        if (!constantTimeEquals(expectedSig, req.signature())) {
            throw new UnauthorizedException("INVALID_PAYMENT_SIGNATURE", "Payment signature verification failed.");
        }

        if (!"CAPTURED".equals(tx.getStatus())) {
            tx.setGatewayPaymentId(req.gatewayPaymentId());
            tx.setStatus("CAPTURED");
            tx.setWebhookVerified(true);
            tx = paymentRepository.save(tx);
            publishPaymentEvent("PaymentConfirmedEvent", tx);
        }
        return toResponse(tx);
    }

    @Transactional
    public PaymentResponse settleCash(CashPaymentRequest req, String headerIdemKey) {
        String idemKey = resolveIdempotencyKey(headerIdemKey, req.idempotencyKey(), "cash:" + req.orderId());
        var existingOpt = paymentRepository.findByIdempotencyKey(idemKey);
        if (existingOpt.isPresent()) {
            return toResponse(existingOpt.get());
        }

        PaymentTransactionEntity tx = new PaymentTransactionEntity();
        tx.setTransactionRef("CASH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        tx.setOrderId(req.orderId());
        tx.setOrderNumber(req.orderNumber());
        tx.setStoreId(req.storeId());
        tx.setGateway("CASH");
        tx.setMethod("CASH");
        tx.setGatewayOrderId("cash_" + UUID.randomUUID().toString().substring(0, 10));
        tx.setGatewayPaymentId("cash_pay_" + UUID.randomUUID().toString().substring(0, 10));
        tx.setIdempotencyKey(idemKey);
        tx.setAmount(req.amount());
        tx.setCurrency("INR");
        tx.setStatus("CAPTURED");
        tx.setWebhookVerified(true);
        tx = paymentRepository.save(tx);

        publishPaymentEvent("PaymentConfirmedEvent", tx);
        return toResponse(tx);
    }

    @Transactional
    public WebhookAckResponse handleRazorpayWebhook(String rawPayload, String signatureHeader, String eventIdHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new UnauthorizedException("MISSING_WEBHOOK_SIGNATURE", "X-Razorpay-Signature header is required.");
        }
        String expected = hmacSha256Hex(rawPayload, razorpayWebhookSecret);
        if (!constantTimeEquals(expected, signatureHeader.trim())) {
            throw new UnauthorizedException("INVALID_WEBHOOK_SIGNATURE", "Razorpay webhook signature check failed.");
        }

        JsonNode root = parseJson(rawPayload);
        String eventType = root.path("event").asText("payment.captured");
        String providerEventId = (eventIdHeader != null && !eventIdHeader.isBlank())
                ? eventIdHeader.trim()
                : root.path("event_id").asText(root.path("payload").path("payment").path("entity").path("id").asText("rzp-" + sha256Short(rawPayload)));

        if (webhookRepository.existsByProviderEventId(providerEventId)) {
            return new WebhookAckResponse(true, true, providerEventId, "DUPLICATE_IGNORED");
        }

        recordWebhook("RAZORPAY", providerEventId, eventType, rawPayload);

        JsonNode payEntity = root.path("payload").path("payment").path("entity");
        String gwOrderId = payEntity.path("order_id").asText();
        String gwPaymentId = payEntity.path("id").asText();
        if (!gwOrderId.isBlank()) {
            paymentRepository.findByGatewayOrderId(gwOrderId).ifPresent(tx -> {
                if ("payment.failed".equals(eventType)) {
                    tx.setStatus("FAILED");
                    tx.setFailureReason(payEntity.path("error_description").asText("Payment failed at gateway"));
                    paymentRepository.save(tx);
                    publishPaymentEvent("PaymentFailedEvent", tx);
                } else if (!"CAPTURED".equals(tx.getStatus())) {
                    tx.setGatewayPaymentId(!gwPaymentId.isBlank() ? gwPaymentId : tx.getGatewayPaymentId());
                    tx.setStatus("CAPTURED");
                    tx.setWebhookVerified(true);
                    paymentRepository.save(tx);
                    publishPaymentEvent("PaymentConfirmedEvent", tx);
                }
            });
        }
        return new WebhookAckResponse(true, false, providerEventId, "PROCESSED");
    }

    @Transactional
    public WebhookAckResponse handleStripeWebhook(String rawPayload, String stripeSignatureHeader) {
        if (!verifyStripeSignature(rawPayload, stripeSignatureHeader)) {
            throw new UnauthorizedException("INVALID_WEBHOOK_SIGNATURE", "Stripe webhook signature verification failed.");
        }

        JsonNode root = parseJson(rawPayload);
        String providerEventId = root.path("id").asText("evt_" + sha256Short(rawPayload));
        String eventType = root.path("type").asText("payment_intent.succeeded");

        if (webhookRepository.existsByProviderEventId(providerEventId)) {
            return new WebhookAckResponse(true, true, providerEventId, "DUPLICATE_IGNORED");
        }

        recordWebhook("STRIPE", providerEventId, eventType, rawPayload);

        String piId = root.path("data").path("object").path("id").asText();
        if (!piId.isBlank()) {
            paymentRepository.findByGatewayOrderId(piId).ifPresent(tx -> {
                if ("payment_intent.payment_failed".equals(eventType)) {
                    tx.setStatus("FAILED");
                    tx.setFailureReason("Stripe payment_intent.payment_failed");
                    paymentRepository.save(tx);
                    publishPaymentEvent("PaymentFailedEvent", tx);
                } else if (!"CAPTURED".equals(tx.getStatus())) {
                    tx.setGatewayPaymentId(piId);
                    tx.setStatus("CAPTURED");
                    tx.setWebhookVerified(true);
                    paymentRepository.save(tx);
                    publishPaymentEvent("PaymentConfirmedEvent", tx);
                }
            });
        }
        return new WebhookAckResponse(true, false, providerEventId, "PROCESSED");
    }

    @Transactional
    public RefundResponse refundPayment(UUID paymentId, RefundPaymentRequest req, String headerIdemKey) {
        String idemKey = resolveIdempotencyKey(headerIdemKey, req.idempotencyKey(), "refund:" + paymentId + ":" + req.amount());
        var existingRefund = refundRepository.findByIdempotencyKey(idemKey);
        if (existingRefund.isPresent()) {
            PaymentRefundEntity r = existingRefund.get();
            return new RefundResponse(r.getId(), r.getPaymentId(), r.getRefundRef(), r.getIdempotencyKey(), r.getAmount(), r.getReason(), r.getStatus());
        }

        PaymentTransactionEntity tx = paymentRepository.findById(paymentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Payment", paymentId));
        if (!"CAPTURED".equals(tx.getStatus()) && !"PARTIALLY_REFUNDED".equals(tx.getStatus())) {
            throw new BusinessRuleException("PAYMENT_NOT_REFUNDABLE", "Only captured payments can be refunded.");
        }
        BigDecimal nextRefunded = tx.getRefundedAmount().add(req.amount());
        if (nextRefunded.compareTo(tx.getAmount()) > 0) {
            throw new BusinessRuleException("REFUND_EXCEEDS_CAPTURED", "Total refund exceeds captured amount.");
        }

        tx.setRefundedAmount(nextRefunded);
        tx.setStatus(nextRefunded.compareTo(tx.getAmount()) == 0 ? "REFUNDED" : "PARTIALLY_REFUNDED");
        paymentRepository.save(tx);

        PaymentRefundEntity refund = new PaymentRefundEntity();
        refund.setPaymentId(paymentId);
        refund.setRefundRef("RFND-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        refund.setIdempotencyKey(idemKey);
        refund.setAmount(req.amount());
        refund.setReason(req.reason().trim());
        refund.setStatus("PROCESSED");
        refund = refundRepository.save(refund);

        publishPaymentEvent("PaymentRefundedEvent", tx);
        return new RefundResponse(refund.getId(), refund.getPaymentId(), refund.getRefundRef(), refund.getIdempotencyKey(), refund.getAmount(), refund.getReason(), refund.getStatus());
    }

    @Transactional(readOnly = true)
    public ReconciliationSummaryResponse reconcile() {
        List<PaymentTransactionEntity> all = paymentRepository.findAll();
        long captured = all.stream().filter(t -> "CAPTURED".equals(t.getStatus()) || "PARTIALLY_REFUNDED".equals(t.getStatus()) || "REFUNDED".equals(t.getStatus())).count();
        long pending = all.stream().filter(t -> "PENDING".equals(t.getStatus())).count();
        long failed = all.stream().filter(t -> "FAILED".equals(t.getStatus())).count();
        long refunded = all.stream().filter(t -> "REFUNDED".equals(t.getStatus()) || "PARTIALLY_REFUNDED".equals(t.getStatus())).count();
        BigDecimal capturedAmount = all.stream()
                .filter(t -> !"PENDING".equals(t.getStatus()) && !"FAILED".equals(t.getStatus()))
                .map(PaymentTransactionEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refundedAmount = all.stream()
                .map(PaymentTransactionEntity::getRefundedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long verifiedWebhooks = webhookRepository.count();

        return new ReconciliationSummaryResponse(
                all.size(), captured, pending, failed, refunded, capturedAmount, refundedAmount, verifiedWebhooks
        );
    }

    private void recordWebhook(String gateway, String eventId, String eventType, String payload) {
        PaymentWebhookEventEntity evt = new PaymentWebhookEventEntity();
        evt.setGateway(gateway);
        evt.setProviderEventId(eventId);
        evt.setEventType(eventType);
        evt.setSignatureVerified(true);
        evt.setPayload(payload);
        webhookRepository.save(evt);
    }

    private boolean verifyStripeSignature(String rawPayload, String header) {
        if (header == null || header.isBlank()) return false;
        String timestamp = null;
        String v1Sig = null;
        for (String part : header.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2) {
                if ("t".equals(kv[0])) timestamp = kv[1];
                else if ("v1".equals(kv[0])) v1Sig = kv[1];
            }
        }
        if (timestamp == null || v1Sig == null) return false;
        String expected = hmacSha256Hex(timestamp + "." + rawPayload, stripeWebhookSecret);
        return constantTimeEquals(expected, v1Sig);
    }

    public static String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC-SHA256 computation failed", ex);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private String sha256Short(String raw) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d).substring(0, 16);
        } catch (Exception ex) {
            return UUID.randomUUID().toString();
        }
    }

    private JsonNode parseJson(String raw) {
        try {
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            throw new BusinessRuleException("INVALID_WEBHOOK_JSON", "Malformed webhook JSON payload.");
        }
    }

    private String resolveIdempotencyKey(String headerKey, String bodyKey, String fallback) {
        if (headerKey != null && !headerKey.isBlank()) return headerKey.trim();
        if (bodyKey != null && !bodyKey.isBlank()) return bodyKey.trim();
        return fallback;
    }

    private void publishPaymentEvent(String eventType, PaymentTransactionEntity tx) {
        try {
            UUID actorId = UserContextHolder.get().map(UserContext::userId).orElse(null);
            DomainEvent<Map<String, Object>> event = DomainEvent.of(
                    eventType,
                    "payment-service",
                    tx.getStoreId(),
                    actorId,
                    Map.of(
                            "paymentId", tx.getId(),
                            "orderId", tx.getOrderId(),
                            "transactionRef", tx.getTransactionRef(),
                            "gateway", tx.getGateway(),
                            "method", tx.getMethod(),
                            "amount", tx.getAmount(),
                            "refundedAmount", tx.getRefundedAmount(),
                            "status", tx.getStatus()
                    )
            );
            String json = objectMapper.writeValueAsString(event);

            PaymentOutboxEventEntity outbox = new PaymentOutboxEventEntity();
            outbox.setAggregateType("Payment");
            outbox.setAggregateId(tx.getId());
            outbox.setEventType(eventType);
            outbox.setTopic(PAYMENT_TOPIC);
            outbox.setPartitionKey(tx.getOrderId().toString());
            outbox.setPayload(json);
            if (kafkaTemplate != null) {
                try {
                    kafkaTemplate.send(PAYMENT_TOPIC, tx.getOrderId().toString(), json);
                    outbox.setStatus(OutboxStatus.PUBLISHED);
                    outbox.setPublishedAt(Instant.now());
                } catch (Exception ex) {
                    log.debug("Kafka unavailable, outbox remains PENDING: {}", ex.getMessage());
                }
            }
            outboxRepository.save(outbox);
        } catch (Exception ex) {
            log.warn("Failed recording payment outbox event {}: {}", eventType, ex.getMessage());
        }
    }

    private PaymentResponse toResponse(PaymentTransactionEntity tx) {
        return new PaymentResponse(
                tx.getId(), tx.getTransactionRef(), tx.getOrderId(), tx.getOrderNumber(),
                tx.getStoreId(), tx.getGateway(), tx.getMethod(), tx.getGatewayOrderId(),
                tx.getGatewayPaymentId(), tx.getIdempotencyKey(), tx.getAmount(), tx.getRefundedAmount(),
                tx.getCurrency(), tx.getStatus(), tx.isWebhookVerified(),
                "RAZORPAY".equals(tx.getGateway()) ? razorpayKeyId : tx.getGatewayOrderId(),
                tx.getCreatedAt()
        );
    }
}
