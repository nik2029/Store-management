package com.storesphere.invoices;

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

import java.nio.charset.StandardCharsets;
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
        "spring.datasource.url=jdbc:h2:mem:invoicedb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class InvoiceBillingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void computesIntraAndInterStateGstGeneratesPdfAndIssuesCreditNotes() throws Exception {
        UUID actor = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        // 1. Intra-state (27 -> 27), tax-exclusive 1000 @ 18% -> CGST=90, SGST=90, IGST=0, Total=1180
        MvcResult intraRes = mockMvc.perform(post("/api/v1/invoices")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ACCOUNTANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "orderNumber": "ORD-201",
                                  "storeId": "%s",
                                  "storeName": "Mumbai Flagship",
                                  "storeGstin": "27AABCS1429B1Z5",
                                  "storeStateCode": "27",
                                  "customerName": "Rohan Traders",
                                  "customerStateCode": "27",
                                  "items": [
                                    {"sku": "DRILL-18V", "productName": "Drill", "hsnCode": "8467", "quantity": 1, "unitPrice": 1000.00, "taxInclusive": false, "gstRate": 18.00}
                                  ]
                                }
                                """.formatted(UUID.randomUUID(), storeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.supplyType").value("INTRA_STATE"))
                .andExpect(jsonPath("$.data.cgstTotal").value(90.00))
                .andExpect(jsonPath("$.data.sgstTotal").value(90.00))
                .andExpect(jsonPath("$.data.igstTotal").value(0.00))
                .andExpect(jsonPath("$.data.grandTotal").value(1180.00))
                .andReturn();

        String invId = objectMapper.readTree(intraRes.getResponse().getContentAsString()).path("data").path("id").asText();

        // Download real OpenPDF bytes (%PDF-)
        byte[] pdfBytes = mockMvc.perform(get("/api/v1/invoices/" + invId + "/pdf")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ACCOUNTANT"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        // Issue Credit Note
        mockMvc.perform(post("/api/v1/invoices/" + invId + "/credit-note")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ACCOUNTANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taxableAmount\":500.00,\"gstRate\":18.00,\"reason\":\"Damaged accessory\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.cgstAmount").value(45.00))
                .andExpect(jsonPath("$.data.sgstAmount").value(45.00))
                .andExpect(jsonPath("$.data.totalAmount").value(590.00));

        // 2. Inter-state (27 -> 29), tax-inclusive 1180 @ 18% -> Taxable=1000, CGST=0, SGST=0, IGST=180
        mockMvc.perform(post("/api/v1/invoices")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ACCOUNTANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderId": "%s",
                                  "orderNumber": "ORD-202",
                                  "storeId": "%s",
                                  "storeName": "Mumbai Flagship",
                                  "storeGstin": "27AABCS1429B1Z5",
                                  "storeStateCode": "27",
                                  "customerName": "Bengaluru Builders",
                                  "customerStateCode": "29",
                                  "items": [
                                    {"sku": "DRILL-18V", "productName": "Drill", "hsnCode": "8467", "quantity": 1, "unitPrice": 1180.00, "taxInclusive": true, "gstRate": 18.00}
                                  ]
                                }
                                """.formatted(UUID.randomUUID(), storeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.supplyType").value("INTER_STATE"))
                .andExpect(jsonPath("$.data.taxableValue").value(1000.00))
                .andExpect(jsonPath("$.data.cgstTotal").value(0.00))
                .andExpect(jsonPath("$.data.sgstTotal").value(0.00))
                .andExpect(jsonPath("$.data.igstTotal").value(180.00))
                .andExpect(jsonPath("$.data.grandTotal").value(1180.00));
    }
}
