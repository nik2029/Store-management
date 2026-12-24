package com.storesphere.reporting.repository;

import com.storesphere.reporting.entity.PaymentSummaryProjectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentSummaryProjectionRepository extends JpaRepository<PaymentSummaryProjectionEntity, UUID> {
    Optional<PaymentSummaryProjectionEntity> findByGatewayAndMethod(String gateway, String method);
}
