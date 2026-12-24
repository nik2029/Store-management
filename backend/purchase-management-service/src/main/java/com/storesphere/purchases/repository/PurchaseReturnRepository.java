package com.storesphere.purchases.repository;

import com.storesphere.purchases.entity.PurchaseReturnEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseReturnRepository extends JpaRepository<PurchaseReturnEntity, UUID> {
    List<PurchaseReturnEntity> findAllByPoId(UUID poId);
}
