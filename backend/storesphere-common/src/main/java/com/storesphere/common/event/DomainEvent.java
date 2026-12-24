package com.storesphere.common.event;

import org.slf4j.MDC;

import java.time.Instant;
import java.util.UUID;

/**
 * Standard Kafka domain event envelope across all StoreSphere microservices.
 */
public record DomainEvent<T>(
        UUID eventId,
        String eventType,
        String eventVersion,
        Instant occurredAt,
        String producer,
        String correlationId,
        UUID storeId,
        UUID actorId,
        T payload
) {
    public static <T> DomainEvent<T> of(
            String eventType,
            String producer,
            UUID storeId,
            UUID actorId,
            T payload
    ) {
        return new DomainEvent<>(
                UUID.randomUUID(),
                eventType,
                "1.0",
                Instant.now(),
                producer,
                MDC.get("correlationId"),
                storeId,
                actorId,
                payload
        );
    }
}
