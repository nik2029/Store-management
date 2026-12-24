package com.storesphere.reporting.repository;

import com.storesphere.reporting.entity.InventorySnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshotEntity, UUID> {
    Optional<InventorySnapshotEntity> findByLocationIdAndSkuIgnoreCase(UUID locationId, String sku);
}
