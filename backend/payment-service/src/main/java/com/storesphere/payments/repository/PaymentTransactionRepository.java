package com.storesphere.payments.repository;

import com.storesphere.payments.entity.PaymentTransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransactionEntity, UUID> {
    Page<PaymentTransactionEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Optional<PaymentTransactionEntity> findByIdempotencyKey(String idempotencyKey);
    Optional<PaymentTransactionEntity> findByGatewayOrderId(String gatewayOrderId);
    Optional<PaymentTransactionEntity> findByOrderId(UUID orderId);
}
