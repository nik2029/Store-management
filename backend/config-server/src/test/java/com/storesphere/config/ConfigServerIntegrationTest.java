package com.storesphere.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@TestPropertySource(properties = {
        "CONFIG_SERVER_USERNAME=test_cfg_user",
        "CONFIG_SERVER_PASSWORD=test_cfg_pass",
        "CONFIG_REPO_LOCATION=file:../../infrastructure/config-repo"
})
class ConfigServerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthProbeIsAccessibleWithoutAuthentication() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("UP");
    }

    @Test
    void configEndpointsRequireHttpBasicAuthAndServeGatewayConfig() {
        ResponseEntity<String> unauthenticated = restTemplate.getForEntity("/api-gateway/default", String.class);
        assertThat(unauthenticated.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<String> authenticated = restTemplate
                .withBasicAuth("test_cfg_user", "test_cfg_pass")
                .getForEntity("/api-gateway/default", String.class);
        assertThat(authenticated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(authenticated.getBody()).contains("api-gateway");
    }
}
