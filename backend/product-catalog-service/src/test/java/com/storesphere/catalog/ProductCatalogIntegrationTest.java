package com.storesphere.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:catalogdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
})
class ProductCatalogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void supportsFullCatalogLifecycleQrExportImageValidationAndBulkCsv() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        MvcResult created = mockMvc.perform(post("/api/v1/products")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brandName": "Bosch",
                                  "name": "Cordless Drill Kit",
                                  "hsnCode": "8467",
                                  "gstRate": 18.00,
                                  "taxInclusive": true,
                                  "variants": [
                                    {
                                      "sku": "DRILL-PRO-18V",
                                      "barcode": "8901234567890",
                                      "size": "18V",
                                      "color": "Blue",
                                      "unitCode": "PCS",
                                      "costPrice": 3200.00,
                                      "retailPrice": 4999.00,
                                      "wholesalePrice": 4200.00,
                                      "lowStockThreshold": 5
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.variants[0].sku").value("DRILL-PRO-18V"))
                .andReturn();

        JsonNode productNode = objectMapper.readTree(created.getResponse().getContentAsString()).path("data");
        String productId = productNode.path("id").asText();
        String variantId = productNode.path("variants").get(0).path("id").asText();

        // Public barcode lookup & QR PNG
        mockMvc.perform(get("/api/v1/products/barcode/8901234567890"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sku").value("DRILL-PRO-18V"));

        byte[] qrBytes = mockMvc.perform(get("/api/v1/products/variants/" + variantId + "/qr"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(qrBytes.length).isGreaterThan(100);

        // Store-specific pricing override
        mockMvc.perform(put("/api/v1/products/" + variantId + "/store-pricing")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"storeId":"%s","retailPrice":4799.00,"wholesalePrice":4100.00}
                                """.formatted(storeId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storeRetailPrice").value(4799.00));

        // Reject spoofed SVG/script pretending to be PNG
        MockMultipartFile spoofed = new MockMultipartFile("file", "evil.png", "image/png", "<svg>xss</svg>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/products/" + productId + "/images")
                        .file(spoofed)
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_IMAGE_TYPE"));

        // Valid PNG magic bytes accepted
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01};
        MockMultipartFile validPng = new MockMultipartFile("file", "drill.png", "image/png", pngHeader);
        mockMvc.perform(multipart("/api/v1/products/" + productId + "/images")
                        .file(validPng)
                        .param("primary", "true")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.contentType").value("image/png"));

        // CSV import & XLSX export
        String csv = "sku,name,cost,retail\nBOLT-M8-SS,Stainless Bolt M8,12.50,25.00\n";
        MockMultipartFile csvFile = new MockMultipartFile("file", "bulk.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/products/import")
                        .file(csvFile)
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.importedCount").value(1));

        byte[] xlsxBytes = mockMvc.perform(get("/api/v1/products/export")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(xlsxBytes.length).isGreaterThan(500);
    }
}
