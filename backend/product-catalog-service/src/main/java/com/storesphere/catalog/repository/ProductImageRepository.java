package com.storesphere.catalog.repository;

import com.storesphere.catalog.entity.ProductImageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProductImageRepository extends JpaRepository<ProductImageEntity, UUID> {
    List<ProductImageEntity> findAllByProductIdOrderBySortOrderAscCreatedAtAsc(UUID productId);
}
