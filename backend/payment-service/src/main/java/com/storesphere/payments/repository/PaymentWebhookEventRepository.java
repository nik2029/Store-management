package com.storesphere.payments.repository;

import com.storesphere.payments.entity.PaymentWebhookEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PaymentWebhookEventRepository extends JpaRepository<PaymentWebhookEventEntity, UUID> {
    boolean existsByProviderEventId(String providerEventId);
}
