package com.storesphere.audit;

import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:auditdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class AuditLogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void masksActorEmailEnforcesRbacAndExportsImmutableAuditLogs() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        mockMvc.perform(post("/internal/v1/audit-logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "actorId": "%s",
                                  "actorEmail": "rohan.sharma@storesphere.io",
                                  "actorRole": "ORG_ADMIN",
                                  "action": "ORDER_CANCELLED",
                                  "entityType": "Order",
                                  "entityId": "ORD-991",
                                  "storeId": "%s",
                                  "diffPayload": "{\\"status\\":\\"CANCELLED\\"}"
                                }
                                """.formatted(adminId, storeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.actorEmailMasked").value("r***a@storesphere.io"));

        // Cashier forbidden from viewing global audit trail
        mockMvc.perform(get("/api/v1/audit-logs")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CASHIER"))
                .andExpect(status().isForbidden());

        // Org Admin can query and export
        mockMvc.perform(get("/api/v1/audit-logs?entityType=Order")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].action").value("ORDER_CANCELLED"));

        byte[] xlsxBytes = mockMvc.perform(get("/api/v1/audit-logs/export")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "SUPER_ADMIN"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(xlsxBytes.length).isGreaterThan(500);
    }
}
