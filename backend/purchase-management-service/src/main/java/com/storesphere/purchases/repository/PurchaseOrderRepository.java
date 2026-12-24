package com.storesphere.purchases.repository;

import com.storesphere.purchases.entity.PurchaseOrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrderEntity, UUID> {
    Page<PurchaseOrderEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<PurchaseOrderEntity> findAllBySupplierIdOrderByCreatedAtDesc(UUID supplierId, Pageable pageable);
}
