package com.storesphere.orders.repository;

import com.storesphere.orders.entity.PosRegisterEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PosRegisterRepository extends JpaRepository<PosRegisterEntity, UUID> {
    List<PosRegisterEntity> findAllByStoreId(UUID storeId);
    boolean existsByRegisterCodeIgnoreCase(String code);
}
