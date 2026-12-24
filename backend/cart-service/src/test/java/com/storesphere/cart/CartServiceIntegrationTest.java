package com.storesphere.cart;

import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:cartdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"
})
class CartServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void mergesGuestCartIntoAuthenticatedUserCartAndAppliesCoupon() throws Exception {
        String guestId = "guest-session-42";
        UUID userId = UUID.randomUUID();

        // Guest adds 2 items
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("X-Guest-Id", guestId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"DRILL-18V","productName":"Cordless Drill","quantity":2,"unitPrice":2500.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subtotal").value(5000.00));

        // Authenticated user merges guest cart
        mockMvc.perform(post("/api/v1/cart/merge")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guestId\":\"" + guestId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].sku").value("DRILL-18V"))
                .andExpect(jsonPath("$.data.subtotal").value(5000.00));

        // Apply coupon
        mockMvc.perform(post("/api/v1/cart/apply-coupon")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"couponCode\":\"SAVE500\",\"discountAmount\":500.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.grandTotal").value(4500.00));

        // Clear cart
        mockMvc.perform(delete("/api/v1/cart")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/cart")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }
}
