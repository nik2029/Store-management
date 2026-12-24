package com.storesphere.notifications.controller;

import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import com.storesphere.notifications.dto.NotificationDtos.*;
import com.storesphere.notifications.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/api/v1/notifications")
    public PagedResponse<NotificationResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return PagedResponse.from(notificationService.listNotifications(page, size));
    }

    @PostMapping({"/api/v1/notifications", "/internal/v1/notifications"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<NotificationResponse> dispatch(@Valid @RequestBody DispatchNotificationRequest request) {
        return ApiResponse.ok(notificationService.dispatch(request));
    }

    @PatchMapping("/api/v1/notifications/{id}/read")
    public ApiResponse<NotificationResponse> markRead(@PathVariable UUID id) {
        return ApiResponse.ok(notificationService.markRead(id));
    }

    @PostMapping("/api/v1/notifications/read-all")
    public ApiResponse<Map<String, Integer>> markAllRead() {
        return ApiResponse.ok(Map.of("updatedCount", notificationService.markAllRead()));
    }

    @PostMapping("/api/v1/notifications/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','STORE_MANAGER')")
    public ApiResponse<AnnouncementResponse> announce(@Valid @RequestBody CreateAnnouncementRequest request) {
        return ApiResponse.ok(notificationService.broadcastAnnouncement(request));
    }
}
