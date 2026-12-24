package com.storesphere.reporting.repository;

import com.storesphere.reporting.entity.PurchaseSummaryProjectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseSummaryProjectionRepository extends JpaRepository<PurchaseSummaryProjectionEntity, UUID> {
    Optional<PurchaseSummaryProjectionEntity> findBySupplierId(UUID supplierId);
}
