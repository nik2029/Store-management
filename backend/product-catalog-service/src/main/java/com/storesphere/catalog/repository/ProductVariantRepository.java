package com.storesphere.catalog.repository;

import com.storesphere.catalog.entity.ProductVariantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductVariantRepository extends JpaRepository<ProductVariantEntity, UUID> {
    List<ProductVariantEntity> findAllByProductId(UUID productId);
    Optional<ProductVariantEntity> findBySkuIgnoreCase(String sku);
    Optional<ProductVariantEntity> findByBarcode(String barcode);
    boolean existsBySkuIgnoreCase(String sku);
}
