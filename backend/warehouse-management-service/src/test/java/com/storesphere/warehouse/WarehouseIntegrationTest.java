package com.storesphere.warehouse;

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
        "spring.datasource.url=jdbc:h2:mem:whdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class WarehouseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void validatesCapacityAndAllocatesStockToStore() throws Exception {
        UUID mgr = UUID.randomUUID();
        MvcResult created = mockMvc.perform(post("/api/v1/warehouses")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "WAREHOUSE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"WH-MUM-A","name":"Bhiwandi Mega Hub","city":"Mumbai","stateCode":"27","capacityUnits":500}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String whId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/warehouses/" + whId + "/bins")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "WAREHOUSE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"zone":"Bulk","aisle":"A1","binCode":"A1-R1","maxCapacity":600,"sku":"CEM-50","currentQty":550}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("WAREHOUSE_CAPACITY_EXCEEDED"));

        mockMvc.perform(post("/api/v1/warehouses/" + whId + "/bins")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "WAREHOUSE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"zone":"Bulk","aisle":"A1","binCode":"A1-R1","maxCapacity":500,"sku":"CEM-50","currentQty":300}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/warehouses/" + whId + "/allocations")
                        .header(StoreSphereHeaders.USER_ID, mgr.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "WAREHOUSE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStoreId\":\"" + UUID.randomUUID() + "\",\"sku\":\"CEM-50\",\"quantity\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ALLOCATED"));
    }
}
