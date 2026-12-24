package com.storesphere.purchases.repository;

import com.storesphere.purchases.entity.PurchaseOrderItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItemEntity, UUID> {
    List<PurchaseOrderItemEntity> findAllByPoId(UUID poId);
    Optional<PurchaseOrderItemEntity> findByPoIdAndSkuIgnoreCase(UUID poId, String sku);
}
