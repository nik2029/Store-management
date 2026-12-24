package com.storesphere.stores;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:storedb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class StoreManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void enforcesStoreLevelIsolationAndLifecycle() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        MvcResult created = mockMvc.perform(post("/api/v1/stores")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "organizationId": "%s",
                                  "storeCode": "STR-MUM-01",
                                  "name": "Mumbai Flagship",
                                  "city": "Mumbai",
                                  "state": "Maharashtra",
                                  "stateCode": "27",
                                  "gstin": "27AABCS1429B1Z5",
                                  "allowNegativeStock": false
                                }
                                """.formatted(orgId)))
                .andExpect(status().isCreated())
                .andReturn();

        String storeId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Store manager assigned to a DIFFERENT store gets 403 Forbidden
        UUID otherStore = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/stores/" + storeId)
                        .header(StoreSphereHeaders.USER_ID, UUID.randomUUID().toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .header(StoreSphereHeaders.USER_STORES, otherStore.toString()))
                .andExpect(status().isForbidden());

        // Assigned store manager can close and inspect activity
        mockMvc.perform(post("/api/v1/stores/" + storeId + "/close")
                        .header(StoreSphereHeaders.USER_ID, UUID.randomUUID().toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .header(StoreSphereHeaders.USER_STORES, storeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.open").value(false));

        mockMvc.perform(get("/api/v1/stores/" + storeId + "/activity")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }
}
