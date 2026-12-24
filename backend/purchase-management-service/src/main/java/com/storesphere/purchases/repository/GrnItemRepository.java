package com.storesphere.purchases.repository;

import com.storesphere.purchases.entity.GrnItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GrnItemRepository extends JpaRepository<GrnItemEntity, UUID> {
    List<GrnItemEntity> findAllByGrnId(UUID grnId);
}
