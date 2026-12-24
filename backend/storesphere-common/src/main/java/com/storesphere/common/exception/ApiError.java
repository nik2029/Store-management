package com.storesphere.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * RFC 7807 compatible error representation with StoreSphere error code & trace correlation ID.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String type,
        String title,
        int status,
        String detail,
        String instance,
        String errorCode,
        String correlationId,
        Instant timestamp,
        List<FieldViolation> fieldErrors
) {
    public record FieldViolation(String field, String message) {
    }

    public static ApiError of(
            int status,
            String title,
            String detail,
            String instance,
            String errorCode,
            String correlationId,
            List<FieldViolation> fieldErrors
    ) {
        String normalizedCode = errorCode != null ? errorCode : "INTERNAL_ERROR";
        String typeUri = "https://errors.storesphere.io/" + normalizedCode.toLowerCase().replace('_', '-');
        return new ApiError(
                typeUri,
                title,
                status,
                detail,
                instance,
                normalizedCode,
                correlationId,
                Instant.now(),
                fieldErrors == null || fieldErrors.isEmpty() ? null : fieldErrors
        );
    }
}
