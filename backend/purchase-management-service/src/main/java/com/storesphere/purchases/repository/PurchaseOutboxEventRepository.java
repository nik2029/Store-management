package com.storesphere.purchases.repository;

import com.storesphere.purchases.entity.PurchaseOutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PurchaseOutboxEventRepository extends JpaRepository<PurchaseOutboxEventEntity, UUID> {
}
