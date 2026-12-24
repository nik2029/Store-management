package com.storesphere.gateway;

import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@TestPropertySource(properties = {
        "spring.config.import=",
        "management.health.redis.enabled=false",
        "spring.cloud.gateway.server.webflux.default-filters=",
        "spring.cloud.gateway.server.webflux.routes[0].id=test-fallback-only",
        "spring.cloud.gateway.server.webflux.routes[0].uri=http://localhost:65530",
        "spring.cloud.gateway.server.webflux.routes[0].predicates[0]=Path=/api/v1/test-only/**"
})
class ApiGatewayIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ReactiveJwtDecoder reactiveJwtDecoder;

    @Test
    void healthEndpointIsPermittedAndSetsSecurityAndCorrelationHeaders() {
        webTestClient.get()
                .uri("/actuator/health")
                .header(StoreSphereHeaders.CORRELATION_ID, "gw-test-corr-1")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(StoreSphereHeaders.CORRELATION_ID, "gw-test-corr-1")
                .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
                .expectHeader().valueEquals("X-Frame-Options", "DENY");
    }

    @Test
    void internalRoutesAreStrictlyDeniedFromExternalAccess() {
        webTestClient.get()
                .uri("/internal/inventory/reserve")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedApiRequiresAuthentication() {
        webTestClient.post()
                .uri("/api/v1/orders")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void fallbackEndpointReturnsRfc7807ServiceUnavailable() {
        webTestClient.get()
                .uri("/fallback/order-management-service")
                .header(StoreSphereHeaders.CORRELATION_ID, "corr-fallback-503")
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("SERVICE_UNAVAILABLE")
                .jsonPath("$.correlationId").isEqualTo("corr-fallback-503")
                .jsonPath("$.status").isEqualTo(503);
    }

    @Test
    void apiResponsesIncludeNoStoreCacheControl() {
        webTestClient.get()
                .uri("/api/v1/orders/123")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals(HttpHeaders.CACHE_CONTROL, "no-store");
    }
}
