package com.storesphere.warehouse.repository;

import com.storesphere.warehouse.entity.WarehouseAllocationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WarehouseAllocationRepository extends JpaRepository<WarehouseAllocationEntity, UUID> {
    List<WarehouseAllocationEntity> findAllByWarehouseIdOrderByCreatedAtDesc(UUID warehouseId);
}
