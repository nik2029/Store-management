package com.storesphere.orders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:orderdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class OrderManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void enforcesStrictFsmTransitionsIdempotencyPartialCancelAndPosShiftReconciliation() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        String idem = UUID.randomUUID().toString();

        // 1. Create order (PENDING_PAYMENT)
        MvcResult r1 = mockMvc.perform(post("/api/v1/orders")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .header(StoreSphereHeaders.IDEMPOTENCY_KEY, idem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "storeId": "%s",
                                  "channel": "ONLINE",
                                  "storeStateCode": "27",
                                  "customerStateCode": "27",
                                  "items": [
                                    {"sku": "DRILL-18V", "productName": "Drill", "quantity": 2, "unitPrice": 1000.00, "gstRate": 18.00}
                                  ]
                                }
                                """.formatted(storeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.cgstAmount").value(180.00))
                .andExpect(jsonPath("$.data.sgstAmount").value(180.00))
                .andExpect(jsonPath("$.data.grandTotal").value(2360.00))
                .andReturn();

        String orderId = objectMapper.readTree(r1.getResponse().getContentAsString()).path("data").path("id").asText();

        // Duplicate Idempotency-Key returns same order
        mockMvc.perform(post("/api/v1/orders")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .header(StoreSphereHeaders.IDEMPOTENCY_KEY, idem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "storeId": "%s",
                                  "channel": "ONLINE",
                                  "items": [{"sku": "DRILL-18V", "quantity": 2, "unitPrice": 1000.00}]
                                }
                                """.formatted(storeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(orderId));

        // 2. Invalid FSM transition PENDING_PAYMENT -> SHIPPED must fail with 409 Conflict
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/transition")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"SHIPPED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INVALID_ORDER_STATE_TRANSITION"));

        // 3. Partial cancel 1 unit -> totals drop to half (1180.00)
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/partial-cancel")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Only need 1\",\"items\":[{\"sku\":\"DRILL-18V\",\"cancelQty\":1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.grandTotal").value(1180.00));

        // 4. POS register -> open shift -> POS cash checkout -> close shift reconciliation
        MvcResult regRes = mockMvc.perform(post("/api/v1/pos/registers")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"storeId\":\"" + storeId + "\",\"registerCode\":\"POS-01\",\"label\":\"Main Counter\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String regId = objectMapper.readTree(regRes.getResponse().getContentAsString()).path("data").path("id").asText();

        MvcResult shiftRes = mockMvc.perform(post("/api/v1/pos/registers/" + regId + "/shifts/open")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CASHIER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"openingCash\":2000.00}"))
                .andExpect(status().isCreated())
                .andReturn();
        String shiftId = objectMapper.readTree(shiftRes.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/pos/checkout")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CASHIER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shiftId": "%s",
                                  "paymentMethod": "CASH",
                                  "items": [{"sku": "BOLT-M8", "productName": "Bolt", "quantity": 1, "unitPrice": 100.00, "gstRate": 18.00}]
                                }
                                """.formatted(shiftId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PAYMENT_CONFIRMED"));

        mockMvc.perform(post("/api/v1/pos/shifts/" + shiftId + "/close")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CASHIER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"countedCash\":2118.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expectedCash").value(2118.00))
                .andExpect(jsonPath("$.data.discrepancy").value(0.00));
    }
}
