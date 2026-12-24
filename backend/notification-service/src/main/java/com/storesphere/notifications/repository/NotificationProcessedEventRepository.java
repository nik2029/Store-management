package com.storesphere.notifications.repository;

import com.storesphere.notifications.entity.NotificationProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationProcessedEventRepository extends JpaRepository<NotificationProcessedEventEntity, UUID> {
}
