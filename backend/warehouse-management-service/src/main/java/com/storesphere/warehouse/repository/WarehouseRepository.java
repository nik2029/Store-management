package com.storesphere.warehouse.repository;

import com.storesphere.warehouse.entity.WarehouseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WarehouseRepository extends JpaRepository<WarehouseEntity, UUID> {
    Page<WarehouseEntity> findAllByDeletedAtIsNull(Pageable pageable);
    Optional<WarehouseEntity> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByCodeIgnoreCaseAndDeletedAtIsNull(String code);
}
