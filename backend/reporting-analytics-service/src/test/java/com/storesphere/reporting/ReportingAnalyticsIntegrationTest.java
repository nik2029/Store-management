package com.storesphere.reporting;

import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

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
        "spring.datasource.url=jdbc:h2:mem:reportdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class ReportingAnalyticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void computesGstPnlDashboardAndExportsRealPdfAndXlsx() throws Exception {
        UUID actor = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        mockMvc.perform(post("/internal/v1/reports/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "storeId": "%s",
                                  "storeName": "Mumbai Flagship",
                                  "ordersCount": 3,
                                  "grossSales": 11800.00,
                                  "discountTotal": 0.00,
                                  "cgstTotal": 900.00,
                                  "sgstTotal": 900.00,
                                  "igstTotal": 0.00,
                                  "cogsTotal": 6000.00,
                                  "sku": "DRILL-18V",
                                  "productName": "Cordless Drill",
                                  "unitsSold": 3
                                }
                                """.formatted(storeId)))
                .andExpect(status().isAccepted());

        mockMvc.perform(get("/api/v1/reports/pnl")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ACCOUNTANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.netSalesExclTax").value(10000.00))
                .andExpect(jsonPath("$.data.grossProfit").value(4000.00))
                .andExpect(jsonPath("$.data.grossMarginPct").value(40.00));

        mockMvc.perform(get("/api/v1/reports/tax-gst")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ACCOUNTANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalGstLiability").value(1800.00));

        byte[] pdfBytes = mockMvc.perform(get("/api/v1/reports/export?format=PDF")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        byte[] xlsxBytes = mockMvc.perform(get("/api/v1/reports/export?format=XLSX")
                        .header(StoreSphereHeaders.USER_ID, actor.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(xlsxBytes.length).isGreaterThan(500);
    }
}
