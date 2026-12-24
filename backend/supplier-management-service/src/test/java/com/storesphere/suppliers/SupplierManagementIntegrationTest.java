package com.storesphere.suppliers;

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
        "spring.datasource.url=jdbc:h2:mem:supdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class SupplierManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void managesSupplierCatalogPayablesPaymentsAndLedger() throws Exception {
        UUID adminId = UUID.randomUUID();
        MvcResult res = mockMvc.perform(post("/api/v1/suppliers")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "SUP-BLR-01",
                                  "legalName": "Apex Industrial Supplies Pvt Ltd",
                                  "gstin": "29AABCA1234D1Z2",
                                  "contactName": "Vikram Rao",
                                  "email": "vikram@apex.in",
                                  "phone": "+919876543210",
                                  "city": "Bengaluru",
                                  "stateCode": "29"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String supId = objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/suppliers/" + supId + "/catalog")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "INVENTORY_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"BOLT-M8-SS","productName":"Stainless Bolt M8","unitCost":11.50,"leadTimeDays":4,"minOrderQty":100}
                                """))
                .andExpect(status().isCreated());

        // Accrue payable 5000, pay 3000 -> balance 2000
        mockMvc.perform(post("/internal/v1/suppliers/" + supId + "/ledger/payable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"referenceNumber\":\"GRN-1001\",\"amount\":5000.00,\"notes\":\"Batch 1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.balanceAfter").value(5000.00));

        mockMvc.perform(post("/api/v1/suppliers/" + supId + "/payments")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ACCOUNTANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":3000.00,\"method\":\"NEFT\",\"notes\":\"Partial settlement\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/suppliers/" + supId + "/performance")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingBalance").value(2000.00))
                .andExpect(jsonPath("$.data.catalogSkuCount").value(1));
    }
}
