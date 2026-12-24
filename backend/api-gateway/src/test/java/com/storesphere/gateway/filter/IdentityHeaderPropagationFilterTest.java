package com.storesphere.gateway.filter;

import tools.jackson.databind.json.JsonMapper;
import com.storesphere.common.web.StoreSphereHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IdentityHeaderPropagationFilterTest {

    @Test
    @SuppressWarnings("unchecked")
    void stripsSpoofedHeadersAndPropagatesVerifiedJwtClaims() {
        ReactiveStringRedisTemplate redisTemplate = mock(ReactiveStringRedisTemplate.class);
        when(redisTemplate.hasKey("auth:revoked:jti-valid-1")).thenReturn(Mono.just(false));

        ObjectProvider<ReactiveStringRedisTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(redisTemplate);

        IdentityHeaderPropagationFilter filter = new IdentityHeaderPropagationFilter(provider, JsonMapper.builder().build());

        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .jti("jti-valid-1")
                .subject("user-123")
                .claim("orgId", "org-99")
                .claim("roles", List.of("STORE_MANAGER"))
                .claim("storeIds", List.of("store-1", "store-2"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .build();

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/orders")
                .header(StoreSphereHeaders.USER_ID, "spoofed-super-admin")
                .header(StoreSphereHeaders.USER_ROLES, "SUPER_ADMIN")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<org.springframework.http.HttpHeaders> forwardedHeaders = new AtomicReference<>();

        GatewayFilterChain chain = ex -> {
            forwardedHeaders.set(ex.getRequest().getHeaders());
            return Mono.empty();
        };

        StepVerifier.create(
                filter.filter(exchange, chain)
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(new JwtAuthenticationToken(jwt)))
        ).verifyComplete();

        assertThat(forwardedHeaders.get().getFirst(StoreSphereHeaders.USER_ID)).isEqualTo("user-123");
        assertThat(forwardedHeaders.get().getFirst(StoreSphereHeaders.ORG_ID)).isEqualTo("org-99");
        assertThat(forwardedHeaders.get().getFirst(StoreSphereHeaders.USER_ROLES)).isEqualTo("STORE_MANAGER");
        assertThat(forwardedHeaders.get().getFirst(StoreSphereHeaders.USER_STORES)).isEqualTo("store-1,store-2");
    }

    @Test
    @SuppressWarnings("unchecked")
    void rejectsRevokedJwtFromRedisBlacklist() {
        ReactiveStringRedisTemplate redisTemplate = mock(ReactiveStringRedisTemplate.class);
        when(redisTemplate.hasKey("auth:revoked:jti-revoked-9")).thenReturn(Mono.just(true));

        ObjectProvider<ReactiveStringRedisTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(redisTemplate);

        IdentityHeaderPropagationFilter filter = new IdentityHeaderPropagationFilter(provider, JsonMapper.builder().build());

        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .jti("jti-revoked-9")
                .subject("user-123")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/orders"));
        GatewayFilterChain chain = ex -> Mono.error(new AssertionError("Downstream chain must not be called for revoked token"));

        StepVerifier.create(
                filter.filter(exchange, chain)
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(new JwtAuthenticationToken(jwt)))
        ).verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @SuppressWarnings("unchecked")
    void stripsSpoofedHeadersEvenOnUnauthenticatedPublicRoutes() {
        ObjectProvider<ReactiveStringRedisTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);

        IdentityHeaderPropagationFilter filter = new IdentityHeaderPropagationFilter(provider, JsonMapper.builder().build());

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/products")
                .header(StoreSphereHeaders.USER_ID, "spoofed-id")
                .header(StoreSphereHeaders.USER_ROLES, "SUPER_ADMIN")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<org.springframework.http.HttpHeaders> forwardedHeaders = new AtomicReference<>();

        GatewayFilterChain chain = ex -> {
            forwardedHeaders.set(ex.getRequest().getHeaders());
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(forwardedHeaders.get().getFirst(StoreSphereHeaders.USER_ID)).isNull();
        assertThat(forwardedHeaders.get().getFirst(StoreSphereHeaders.USER_ROLES)).isNull();
    }
}
