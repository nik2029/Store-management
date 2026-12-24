package com.storesphere.notifications;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:notifdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void dispatchesNotificationsBroadcastsAnnouncementsAndTracksReadState() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        MvcResult created = mockMvc.perform(post("/internal/v1/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recipientUserId": "%s",
                                  "storeId": "%s",
                                  "title": "Low Stock Alert",
                                  "message": "SKU DRILL-18V dropped below threshold",
                                  "category": "LOW_STOCK",
                                  "severity": "WARNING"
                                }
                                """.formatted(userId, storeId)))
                .andExpect(status().isCreated())
                .andReturn();

        String notifId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/notifications")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].read").value(false));

        mockMvc.perform(patch("/api/v1/notifications/" + notifId + "/read")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));

        mockMvc.perform(post("/api/v1/notifications/announcements")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"storeId\":\"" + storeId + "\",\"title\":\"Festival Sale\",\"message\":\"Diwali hours extended\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Festival Sale"));
    }
}
