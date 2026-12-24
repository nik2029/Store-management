package com.storesphere.inventory.repository;

import com.storesphere.inventory.entity.InventoryOutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InventoryOutboxEventRepository extends JpaRepository<InventoryOutboxEventEntity, UUID> {
}
