package com.storesphere.customers;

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
        "spring.datasource.url=jdbc:h2:mem:custdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class CustomerManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void managesCustomerAddressesLoyaltyAndStoreCredit() throws Exception {
        UUID userId = UUID.randomUUID();
        MvcResult created = mockMvc.perform(post("/api/v1/customers")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Priya Nair",
                                  "email": "priya@example.in",
                                  "phone": "+919820012345",
                                  "stateCode": "27"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String custId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/customers/" + custId + "/addresses")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Home","line1":"12 Marine Drive","city":"Mumbai","state":"Maharashtra","stateCode":"27","postalCode":"400001","defaultAddress":true}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/customers/" + custId + "/loyalty/earn")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\":250,\"reason\":\"Welcome bonus\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loyaltyPoints").value(250));

        mockMvc.perform(post("/api/v1/customers/" + custId + "/store-credit")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountDelta\":1000.00,\"reason\":\"Return credit\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storeCredit").value(1000.00));

        mockMvc.perform(get("/api/v1/customers/segments")
                        .header(StoreSphereHeaders.USER_ID, userId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].customerCount").value(1));
    }
}
