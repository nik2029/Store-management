package com.storesphere.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.MDC;

import java.time.Instant;

/**
 * Standard envelope for successful REST API responses across all StoreSphere microservices.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        String message,
        String correlationId,
        Instant timestamp
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, MDC.get("correlationId"), Instant.now());
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, MDC.get("correlationId"), Instant.now());
    }

    public static ApiResponse<Void> accepted(String message) {
        return new ApiResponse<>(true, null, message, MDC.get("correlationId"), Instant.now());
    }
}
