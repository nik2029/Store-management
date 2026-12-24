package com.storesphere.categories;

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
        "spring.datasource.url=jdbc:h2:mem:catdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"
})
class CategoryManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void buildsParentChildCategoryTreeAndPublicReadsWork() throws Exception {
        UUID admin = UUID.randomUUID();
        MvcResult parent = mockMvc.perform(post("/api/v1/categories")
                        .header(StoreSphereHeaders.USER_ID, admin.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hardware\",\"hsnDefault\":\"7318\",\"defaultGstRate\":18.00}"))
                .andExpect(status().isCreated())
                .andReturn();

        String parentId = objectMapper.readTree(parent.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/categories")
                        .header(StoreSphereHeaders.USER_ID, admin.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "ORG_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":\"" + parentId + "\",\"name\":\"Fasteners\"}"))
                .andExpect(status().isCreated());

        // Public GET works without authentication
        mockMvc.perform(get("/api/v1/categories/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Hardware"))
                .andExpect(jsonPath("$.data[0].children[0].name").value("Fasteners"));
    }
}
