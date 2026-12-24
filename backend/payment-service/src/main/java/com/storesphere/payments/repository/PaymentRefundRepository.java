package com.storesphere.payments.repository;

import com.storesphere.payments.entity.PaymentRefundEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRefundRepository extends JpaRepository<PaymentRefundEntity, UUID> {
    Optional<PaymentRefundEntity> findByIdempotencyKey(String idempotencyKey);
    List<PaymentRefundEntity> findAllByPaymentIdOrderByCreatedAtDesc(UUID paymentId);
}
