package com.storesphere.stores.repository;

import com.storesphere.stores.entity.StoreActivityEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StoreActivityRepository extends JpaRepository<StoreActivityEntity, UUID> {
    Page<StoreActivityEntity> findAllByStoreIdOrderByCreatedAtDesc(UUID storeId, Pageable pageable);
}
