package com.storesphere.notifications.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {}

    public record DispatchNotificationRequest(
            UUID recipientUserId,
            UUID storeId,
            @NotBlank String title,
            @NotBlank String message,
            @NotBlank String category,
            String severity,
            String channel
    ) {}

    public record CreateAnnouncementRequest(
            UUID storeId,
            @NotBlank String title,
            @NotBlank String message,
            String severity
    ) {}

    public record NotificationResponse(
            UUID id,
            UUID recipientUserId,
            UUID storeId,
            String title,
            String message,
            String category,
            String severity,
            String channel,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {}

    public record AnnouncementResponse(
            UUID id,
            UUID storeId,
            String title,
            String message,
            String severity,
            Instant createdAt
    ) {}
}
