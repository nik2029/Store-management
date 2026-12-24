package com.storesphere.purchases;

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
        "spring.datasource.url=jdbc:h2:mem:purchasedb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class PurchaseManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void enforcesMultiLevelApprovalPartialGrnAndPurchaseReturns() throws Exception {
        UUID managerId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID supplierId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        // High value PO (> 50,000) requires 2-step L1 + L2 approval
        MvcResult created = mockMvc.perform(post("/api/v1/purchases/orders")
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierId": "%s",
                                  "destinationId": "%s",
                                  "items": [
                                    {"sku": "CEM-50KG", "productName": "Ultratech Cement", "orderedQty": 200, "unitCost": 350.00, "taxRate": 18.00}
                                  ]
                                }
                                """.formatted(supplierId, storeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.requiresL2Approval").value(true))
                .andReturn();

        String poId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asText();

        // Store manager L1 approval -> L1_APPROVED
        mockMvc.perform(post("/api/v1/purchases/orders/" + poId + "/approve")
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("L1_APPROVED"));

        // Store manager cannot give L2 approval -> 403
        mockMvc.perform(post("/api/v1/purchases/orders/" + poId + "/approve")
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER"))
                .andExpect(status().isForbidden());

        // Org Admin gives L2 final approval -> CONFIRMED
        mockMvc.perform(post("/api/v1/purchases/orders/" + poId + "/approve")
                        .header(StoreSphereHeaders.USER_ID, ownerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        // Partial GRN (120 out of 200)
        mockMvc.perform(post("/api/v1/purchases/orders/" + poId + "/grn")
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Truck 1\",\"items\":[{\"sku\":\"CEM-50KG\",\"receivedQty\":120,\"batchNumber\":\"B1\"}]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/purchases/orders/" + poId)
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PARTIALLY_RECEIVED"));

        // Remaining GRN (80 out of 200) -> RECEIVED
        mockMvc.perform(post("/api/v1/purchases/orders/" + poId + "/grn")
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Truck 2\",\"items\":[{\"sku\":\"CEM-50KG\",\"receivedQty\":80,\"batchNumber\":\"B2\"}]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/purchases/orders/" + poId)
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RECEIVED"));

        // Purchase return of 10 damaged bags
        mockMvc.perform(post("/api/v1/purchases/returns")
                        .header(StoreSphereHeaders.USER_ID, managerId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"poId\":\"" + poId + "\",\"sku\":\"CEM-50KG\",\"quantity\":10,\"reason\":\"Damaged packaging\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.returnAmount").value(3500.0));
    }
}
