package com.storesphere.discounts;

import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:discountdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class DiscountServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void selectsBestOfferAndEnforcesAtomicRedemptionLimit() throws Exception {
        UUID adminId = UUID.randomUUID();
        String future = Instant.now().plus(30, ChronoUnit.DAYS).toString();

        mockMvc.perform(post("/api/v1/discounts/coupons")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "FLAT200",
                                  "title": "Flat 200 Off",
                                  "couponType": "FIXED",
                                  "discountValue": 200.00,
                                  "minOrderAmount": 1000.00,
                                  "usageLimit": 1,
                                  "expiresAt": "%s"
                                }
                                """.formatted(future)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/discounts/coupons")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "VIP20",
                                  "title": "20%% Off Up to 600",
                                  "couponType": "PERCENTAGE",
                                  "discountValue": 20.00,
                                  "maxDiscountCap": 600.00,
                                  "minOrderAmount": 1000.00,
                                  "usageLimit": 10,
                                  "expiresAt": "%s"
                                }
                                """.formatted(future)))
                .andExpect(status().isCreated());

        // Auto-best-offer on 2500 chooses VIP20 (500 > 200)
        mockMvc.perform(post("/api/v1/discounts/evaluate-best")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderAmount\":2500.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.appliedCode").value("VIP20"))
                .andExpect(jsonPath("$.data.discountAmount").value(500.00));

        // Lock FLAT200 once -> succeeds; second order exceeds usageLimit=1 -> 422
        mockMvc.perform(post("/internal/v1/discounts/lock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"couponCode\":\"FLAT200\",\"orderId\":\"" + UUID.randomUUID() + "\",\"orderAmount\":1500.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/internal/v1/discounts/lock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"couponCode\":\"FLAT200\",\"orderId\":\"" + UUID.randomUUID() + "\",\"orderAmount\":1500.00}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("COUPON_INELIGIBLE"));
    }
}
