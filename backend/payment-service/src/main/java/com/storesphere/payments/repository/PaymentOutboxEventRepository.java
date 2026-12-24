package com.storesphere.payments.repository;

import com.storesphere.payments.entity.PaymentOutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PaymentOutboxEventRepository extends JpaRepository<PaymentOutboxEventEntity, UUID> {
}
