package com.storesphere.notifications.service;

import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import com.storesphere.notifications.dto.NotificationDtos.*;
import com.storesphere.notifications.entity.AnnouncementEntity;
import com.storesphere.notifications.entity.NotificationEntity;
import com.storesphere.notifications.repository.AnnouncementRepository;
import com.storesphere.notifications.repository.NotificationRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final AnnouncementRepository announcementRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
            NotificationRepository notificationRepository,
            AnnouncementRepository announcementRepository,
            ObjectProvider<SimpMessagingTemplate> messagingTemplateProvider
    ) {
        this.notificationRepository = notificationRepository;
        this.announcementRepository = announcementRepository;
        this.messagingTemplate = messagingTemplateProvider.getIfAvailable();
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listNotifications(int page, int size) {
        Pageable pageable = SortValidator.toSafePageable(page, size, null, Set.of("createdAt"), Sort.by("createdAt").descending());
        UUID userId = UserContextHolder.get().map(UserContext::userId).orElse(null);
        Page<NotificationEntity> results = userId != null
                ? notificationRepository.findAllByRecipientUserIdOrRecipientUserIdIsNullOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findAllByOrderByCreatedAtDesc(pageable);
        return results.map(this::toResponse);
    }

    @Transactional
    public NotificationResponse dispatch(DispatchNotificationRequest req) {
        NotificationEntity entity = new NotificationEntity();
        entity.setRecipientUserId(req.recipientUserId());
        entity.setStoreId(req.storeId());
        entity.setTitle(req.title().trim());
        entity.setMessage(req.message().trim());
        entity.setCategory(req.category().trim().toUpperCase());
        entity.setSeverity(req.severity() != null ? req.severity().trim().toUpperCase() : "INFO");
        entity.setChannel(req.channel() != null ? req.channel().trim().toUpperCase() : "IN_APP");
        entity = notificationRepository.save(entity);

        NotificationResponse dto = toResponse(entity);
        pushWebSocket(dto);
        return dto;
    }

    @Transactional
    public NotificationResponse markRead(UUID id) {
        NotificationEntity entity = notificationRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Notification", id));
        entity.setReadFlag(true);
        entity.setReadAt(Instant.now());
        return toResponse(notificationRepository.save(entity));
    }

    @Transactional
    public int markAllRead() {
        List<NotificationEntity> unread = notificationRepository.findAllByReadFlagFalse();
        Instant now = Instant.now();
        for (NotificationEntity n : unread) {
            n.setReadFlag(true);
            n.setReadAt(now);
            notificationRepository.save(n);
        }
        return unread.size();
    }

    @Transactional
    public AnnouncementResponse broadcastAnnouncement(CreateAnnouncementRequest req) {
        AnnouncementEntity ann = new AnnouncementEntity();
        ann.setStoreId(req.storeId());
        ann.setTitle(req.title().trim());
        ann.setMessage(req.message().trim());
        ann.setSeverity(req.severity() != null ? req.severity().trim().toUpperCase() : "INFO");
        ann = announcementRepository.save(ann);

        AnnouncementResponse dto = new AnnouncementResponse(
                ann.getId(), ann.getStoreId(), ann.getTitle(), ann.getMessage(), ann.getSeverity(), ann.getCreatedAt()
        );
        if (messagingTemplate != null) {
            String topic = req.storeId() != null
                    ? "/topic/stores/" + req.storeId() + "/announcements"
                    : "/topic/stores/all/announcements";
            messagingTemplate.convertAndSend(topic, dto);
        }
        return dto;
    }

    private void pushWebSocket(NotificationResponse dto) {
        if (messagingTemplate == null) return;
        if (dto.storeId() != null) {
            String suffix = switch (dto.category()) {
                case "LOW_STOCK" -> "inventory";
                case "ORDER" -> "orders";
                case "PAYMENT" -> "payments";
                default -> "announcements";
            };
            messagingTemplate.convertAndSend("/topic/stores/" + dto.storeId() + "/" + suffix, dto);
        }
        if (dto.recipientUserId() != null) {
            messagingTemplate.convertAndSendToUser(dto.recipientUserId().toString(), "/queue/notifications", dto);
        }
    }

    private NotificationResponse toResponse(NotificationEntity n) {
        return new NotificationResponse(
                n.getId(), n.getRecipientUserId(), n.getStoreId(), n.getTitle(), n.getMessage(),
                n.getCategory(), n.getSeverity(), n.getChannel(), n.isReadFlag(), n.getReadAt(), n.getCreatedAt()
        );
    }
}
