package com.storesphere.gateway.filter;

import com.storesphere.common.web.StoreSphereHeaders;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Ensures every incoming request carries a valid X-Correlation-ID header downstream and back to the caller.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdWebFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(StoreSphereHeaders.CORRELATION_ID);
        String correlationId = (incoming != null && !incoming.isBlank() && incoming.length() <= 64)
                ? incoming.trim()
                : UUID.randomUUID().toString();

        ServerHttpRequest mutatedRequest = exchange.getRequest()
                .mutate()
                .header(StoreSphereHeaders.CORRELATION_ID, correlationId)
                .build();

        exchange.getResponse().getHeaders().set(StoreSphereHeaders.CORRELATION_ID, correlationId);
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }
}
