package com.storesphere.inventory.repository;

import com.storesphere.inventory.entity.InventoryItemEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryItemRepository extends JpaRepository<InventoryItemEntity, UUID> {

    @Query("""
            SELECT i FROM InventoryItemEntity i
            WHERE (:locationId IS NULL OR i.locationId = :locationId)
              AND (CAST(:q AS String) IS NULL OR LOWER(i.sku) LIKE LOWER(CONCAT('%', CAST(:q AS String), '%')) OR LOWER(i.productName) LIKE LOWER(CONCAT('%', CAST(:q AS String), '%')))
            """)
    Page<InventoryItemEntity> search(UUID locationId, String q, Pageable pageable);

    Optional<InventoryItemEntity> findByLocationIdAndSkuIgnoreCase(UUID locationId, String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItemEntity i WHERE i.id = :id")
    Optional<InventoryItemEntity> findByIdForUpdate(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItemEntity i WHERE i.locationId = :locationId AND UPPER(i.sku) = UPPER(:sku)")
    Optional<InventoryItemEntity> findByLocationIdAndSkuForUpdate(UUID locationId, String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItemEntity i WHERE i.locationId = :locationId AND i.variantId = :variantId")
    Optional<InventoryItemEntity> findByLocationIdAndVariantIdForUpdate(UUID locationId, UUID variantId);

    @Query("SELECT i FROM InventoryItemEntity i WHERE (i.onHandQty - i.reservedQty) <= i.reorderPoint")
    List<InventoryItemEntity> findLowStockItems();

    List<InventoryItemEntity> findAllByLocationId(UUID locationId);
}
