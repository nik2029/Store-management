package com.storesphere.audit.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public final class AuditDtos {

    private AuditDtos() {}

    public record RecordAuditRequest(
            UUID actorId,
            String actorEmail,
            @NotBlank String actorRole,
            @NotBlank String action,
            @NotBlank String entityType,
            @NotBlank String entityId,
            UUID storeId,
            String storeName,
            String ipAddress,
            String correlationId,
            @NotBlank String diffPayload
    ) {}

    public record AuditLogResponse(
            UUID id,
            UUID actorId,
            String actorEmailMasked,
            String actorRole,
            String action,
            String entityType,
            String entityId,
            UUID storeId,
            String storeName,
            String ipAddress,
            String correlationId,
            String diffPayload,
            Instant occurredAt
    ) {}
}
