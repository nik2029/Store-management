package com.storesphere.inventory.repository;

import com.storesphere.inventory.entity.InventoryProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InventoryProcessedEventRepository extends JpaRepository<InventoryProcessedEventEntity, UUID> {
}
