package com.storesphere.gateway.controller;

import com.storesphere.common.exception.ApiError;
import com.storesphere.common.web.StoreSphereHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Circuit-breaker fallback endpoint returning RFC 7807 503 responses when a downstream service is degraded.
 */
@RestController
@RequestMapping("/fallback")
public class GatewayFallbackController {

    @RequestMapping("/{service}")
    public Mono<ResponseEntity<ApiError>> fallback(
            @PathVariable String service,
            @RequestHeader(value = StoreSphereHeaders.CORRELATION_ID, required = false) String correlationId,
            ServerWebExchange exchange
    ) {
        ApiError error = ApiError.of(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "Service Temporarily Unavailable",
                "Downstream service '" + service + "' is currently unavailable. Please retry shortly.",
                exchange.getRequest().getPath().value(),
                "SERVICE_UNAVAILABLE",
                correlationId,
                null
        );
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(error));
    }
}
