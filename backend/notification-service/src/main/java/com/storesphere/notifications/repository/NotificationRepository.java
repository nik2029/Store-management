package com.storesphere.notifications.repository;

import com.storesphere.notifications.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {
    Page<NotificationEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<NotificationEntity> findAllByRecipientUserIdOrRecipientUserIdIsNullOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    List<NotificationEntity> findAllByReadFlagFalse();
}
