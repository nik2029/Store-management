package com.storesphere.catalog.repository;

import com.storesphere.catalog.entity.StoreProductPriceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StoreProductPriceRepository extends JpaRepository<StoreProductPriceEntity, UUID> {
    Optional<StoreProductPriceEntity> findByVariantIdAndStoreId(UUID variantId, UUID storeId);
}
