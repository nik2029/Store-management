package com.storesphere.warehouse.repository;

import com.storesphere.warehouse.entity.WarehouseBinEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WarehouseBinRepository extends JpaRepository<WarehouseBinEntity, UUID> {
    List<WarehouseBinEntity> findAllByWarehouseIdOrderByZoneAscBinCodeAsc(UUID warehouseId);
}
