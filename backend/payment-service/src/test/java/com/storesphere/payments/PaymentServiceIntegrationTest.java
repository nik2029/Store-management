package com.storesphere.payments;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.web.StoreSphereHeaders;
import com.storesphere.payments.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:paydb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration",
        "storesphere.payments.razorpay.webhook-secret=test_rzp_wh_secret",
        "storesphere.payments.stripe.webhook-secret=test_stripe_wh_secret"
})
class PaymentServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void enforcesIntentIdempotencyWebhookHmacVerificationDeduplicationAndRefunds() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        String idemKey = UUID.randomUUID().toString();

        // 1. Create intent twice with same Idempotency-Key -> same gatewayOrderId returned
        MvcResult r1 = mockMvc.perform(post("/api/v1/payments/intents")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .header(StoreSphereHeaders.IDEMPOTENCY_KEY, idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":"%s","orderNumber":"ORD-101","gateway":"RAZORPAY","method":"UPI","amount":1499.00}
                                """.formatted(orderId)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode p1 = objectMapper.readTree(r1.getResponse().getContentAsString()).path("data");
        String paymentId = p1.path("id").asText();
        String gwOrderId = p1.path("gatewayOrderId").asText();

        mockMvc.perform(post("/api/v1/payments/intents")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .header(StoreSphereHeaders.IDEMPOTENCY_KEY, idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":"%s","orderNumber":"ORD-101","gateway":"RAZORPAY","method":"UPI","amount":1499.00}
                                """.formatted(orderId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.gatewayOrderId").value(gwOrderId));

        // 2. Spoofed Razorpay webhook signature is rejected with 401
        String webhookPayload = """
                {"event":"payment.captured","event_id":"evt_rzp_001","payload":{"payment":{"entity":{"id":"pay_rzp_999","order_id":"%s"}}}}
                """.formatted(gwOrderId).trim();

        mockMvc.perform(post("/api/v1/payments/webhooks/razorpay")
                        .header("X-Razorpay-Signature", "tampered_sig")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_WEBHOOK_SIGNATURE"));

        // 3. Valid HMAC-SHA256 webhook captures payment
        String validSig = PaymentService.hmacSha256Hex(webhookPayload, "test_rzp_wh_secret");
        mockMvc.perform(post("/api/v1/payments/webhooks/razorpay")
                        .header("X-Razorpay-Signature", validSig)
                        .header("X-Razorpay-Event-Id", "evt_rzp_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicate").value(false));

        // 4. Duplicate webhook replay is ignored idempotently
        mockMvc.perform(post("/api/v1/payments/webhooks/razorpay")
                        .header("X-Razorpay-Signature", validSig)
                        .header("X-Razorpay-Event-Id", "evt_rzp_001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicate").value(true));

        mockMvc.perform(get("/api/v1/payments/" + paymentId)
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CAPTURED"))
                .andExpect(jsonPath("$.data.webhookVerified").value(true));

        // 5. Partial refund -> PARTIALLY_REFUNDED
        mockMvc.perform(post("/api/v1/payments/" + paymentId + "/refund")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .header(StoreSphereHeaders.IDEMPOTENCY_KEY, "ref-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":499.00,\"reason\":\"Partial item return\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(499.00));
    }
}
