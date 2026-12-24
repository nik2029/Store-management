package com.storesphere.common.api;

import org.slf4j.MDC;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

/**
 * Standard paginated REST response envelope.
 */
public record PagedResponse<T>(
        boolean success,
        List<T> data,
        PageMetadata page,
        String correlationId,
        Instant timestamp
) {
    public record PageMetadata(
            int number,
            int size,
            long totalElements,
            int totalPages,
            boolean hasNext,
            boolean hasPrevious
    ) {
    }

    public static <T> PagedResponse<T> from(Page<T> springPage) {
        PageMetadata metadata = new PageMetadata(
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages(),
                springPage.hasNext(),
                springPage.hasPrevious()
        );
        return new PagedResponse<>(
                true,
                springPage.getContent(),
                metadata,
                MDC.get("correlationId"),
                Instant.now()
        );
    }
}
