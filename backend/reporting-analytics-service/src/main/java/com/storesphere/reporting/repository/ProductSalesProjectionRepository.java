package com.storesphere.reporting.repository;

import com.storesphere.reporting.entity.ProductSalesProjectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductSalesProjectionRepository extends JpaRepository<ProductSalesProjectionEntity, UUID> {
    Optional<ProductSalesProjectionEntity> findBySkuIgnoreCase(String sku);
    List<ProductSalesProjectionEntity> findAllByOrderByTotalRevenueDesc();
}
