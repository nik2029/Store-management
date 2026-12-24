package com.storesphere.inventory.repository;

import com.storesphere.inventory.entity.InventoryBatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface InventoryBatchRepository extends JpaRepository<InventoryBatchEntity, UUID> {
    List<InventoryBatchEntity> findAllByInventoryItemIdOrderByExpiryDateAscCreatedAtAsc(UUID inventoryItemId);
    List<InventoryBatchEntity> findAllByExpiryDateBeforeAndQuantityGreaterThan(LocalDate date, java.math.BigDecimal zero);
}
