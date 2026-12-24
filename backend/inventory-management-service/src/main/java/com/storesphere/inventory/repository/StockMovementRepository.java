package com.storesphere.inventory.repository;

import com.storesphere.inventory.entity.StockMovementEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovementEntity, UUID> {
    Page<StockMovementEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<StockMovementEntity> findAllByLocationIdOrderByCreatedAtDesc(UUID locationId, Pageable pageable);
    List<StockMovementEntity> findAllByInventoryItemIdAndCreatedAtAfter(UUID inventoryItemId, Instant since);
}
