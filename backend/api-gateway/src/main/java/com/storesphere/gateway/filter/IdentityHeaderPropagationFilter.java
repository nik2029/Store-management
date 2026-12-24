package com.storesphere.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.storesphere.common.exception.ApiError;
import com.storesphere.common.web.StoreSphereHeaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Strips untrusted client identity headers, validates token revocation in Redis,
 * and propagates verified JWT principal claims downstream.
 */
@Component
public class IdentityHeaderPropagationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(IdentityHeaderPropagationFilter.class);
    private static final String REVOKED_KEY_PREFIX = "auth:revoked:";

    private final ReactiveStringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public IdentityHeaderPropagationFilter(
            ObjectProvider<ReactiveStringRedisTemplate> redisTemplateProvider,
            ObjectMapper objectMapper
    ) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest sanitizedRequest = stripUntrustedIdentityHeaders(exchange.getRequest());
        ServerWebExchange sanitizedExchange = exchange.mutate().request(sanitizedRequest).build();

        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .filter(auth -> auth instanceof JwtAuthenticationToken)
                .cast(JwtAuthenticationToken.class)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(optJwt -> optJwt
                        .map(jwtAuth -> checkRevocationAndPropagate(sanitizedExchange, chain, jwtAuth.getToken()))
                        .orElseGet(() -> chain.filter(sanitizedExchange)));
    }

    private Mono<Void> checkRevocationAndPropagate(
            ServerWebExchange exchange,
            GatewayFilterChain chain,
            Jwt jwt
    ) {
        String jti = jwt.getId();
        Mono<Boolean> revokedCheck = (redisTemplate != null && jti != null && !jti.isBlank())
                ? redisTemplate.hasKey(REVOKED_KEY_PREFIX + jti)
                        .onErrorResume(ex -> {
                            log.error("Redis revocation check failed for jti={}: {}", jti, ex.getMessage());
                            return Mono.just(false);
                        })
                : Mono.just(false);

        return revokedCheck.flatMap(isRevoked -> {
            if (Boolean.TRUE.equals(isRevoked)) {
                return rejectRevokedToken(exchange);
            }
            ServerHttpRequest enriched = injectVerifiedHeaders(exchange.getRequest(), jwt);
            return chain.filter(exchange.mutate().request(enriched).build());
        });
    }

    private ServerHttpRequest stripUntrustedIdentityHeaders(ServerHttpRequest request) {
        return request.mutate()
                .headers(headers -> {
                    headers.remove(StoreSphereHeaders.USER_ID);
                    headers.remove(StoreSphereHeaders.ORG_ID);
                    headers.remove(StoreSphereHeaders.USER_ROLES);
                    headers.remove(StoreSphereHeaders.USER_PERMISSIONS);
                    headers.remove(StoreSphereHeaders.USER_STORES);
                })
                .build();
    }

    private ServerHttpRequest injectVerifiedHeaders(ServerHttpRequest request, Jwt jwt) {
        return request.mutate()
                .headers(headers -> {
                    if (jwt.getSubject() != null) {
                        headers.set(StoreSphereHeaders.USER_ID, jwt.getSubject());
                    }
                    String orgId = jwt.getClaimAsString("orgId");
                    if (orgId != null && !orgId.isBlank()) {
                        headers.set(StoreSphereHeaders.ORG_ID, orgId);
                    }
                    String roles = joinClaim(jwt.getClaim("roles"));
                    if (!roles.isEmpty()) {
                        headers.set(StoreSphereHeaders.USER_ROLES, roles);
                    }
                    String permissions = joinClaim(jwt.getClaim("permissions"));
                    if (!permissions.isEmpty()) {
                        headers.set(StoreSphereHeaders.USER_PERMISSIONS, permissions);
                    }
                    String stores = joinClaim(jwt.getClaim("storeIds"));
                    if (!stores.isEmpty()) {
                        headers.set(StoreSphereHeaders.USER_STORES, stores);
                    }
                })
                .build();
    }

    private String joinClaim(Object claim) {
        if (claim instanceof Collection<?> col) {
            return col.stream().map(String::valueOf).collect(Collectors.joining(","));
        }
        return claim != null ? claim.toString() : "";
    }

    private Mono<Void> rejectRevokedToken(ServerWebExchange exchange) {
        String correlationId = exchange.getRequest().getHeaders().getFirst(StoreSphereHeaders.CORRELATION_ID);
        ApiError error = ApiError.of(
                HttpStatus.UNAUTHORIZED.value(),
                "Token Revoked",
                "This access token has been revoked. Please sign in again.",
                exchange.getRequest().getPath().value(),
                "TOKEN_REVOKED",
                correlationId,
                null
        );
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(error);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (JsonProcessingException ex) {
            byte[] fallback = "{\"errorCode\":\"TOKEN_REVOKED\"}".getBytes(StandardCharsets.UTF_8);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(fallback);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }
}
