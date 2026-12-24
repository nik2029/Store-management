package com.storesphere.users;

import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:userdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class UserManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void enforcesRbacAndSeedsAllElevenRoles() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        // Unauthenticated blocked
        mockMvc.perform(get("/api/v1/roles")).andExpect(status().isForbidden());

        // Customer cannot list roles
        mockMvc.perform(get("/api/v1/roles")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "CUSTOMER"))
                .andExpect(status().isForbidden());

        // Super admin lists all 11 seeded roles
        mockMvc.perform(get("/api/v1/roles")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "SUPER_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(11));

        // Create user with store assignment
        String body = """
                {
                  "authUserId": "%s",
                  "organizationId": "%s",
                  "fullName": "Rohan Sharma",
                  "email": "r.sharma@storesphere.io",
                  "employeeCode": "EMP-014",
                  "primaryRole": "STORE_MANAGER",
                  "storeAssignments": [{"storeId": "%s", "roleCode": "STORE_MANAGER", "primaryStore": true}]
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID(), storeId);

        mockMvc.perform(post("/api/v1/users")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "SUPER_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.storeAssignments[0].storeId").value(storeId.toString()));

        // Update permissions on CASHIER
        mockMvc.perform(put("/api/v1/roles/CASHIER/permissions")
                        .header(StoreSphereHeaders.USER_ID, adminId.toString())
                        .header(StoreSphereHeaders.USER_ROLES, "SUPER_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissions\":[\"POS_BILLING\",\"POS_SHIFT_MANAGE\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions.length()").value(2));
    }
}
