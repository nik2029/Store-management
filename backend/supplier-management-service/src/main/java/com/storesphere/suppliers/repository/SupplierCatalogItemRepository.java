package com.storesphere.suppliers.repository;

import com.storesphere.suppliers.entity.SupplierCatalogItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplierCatalogItemRepository extends JpaRepository<SupplierCatalogItemEntity, UUID> {
    List<SupplierCatalogItemEntity> findAllBySupplierIdOrderBySkuAsc(UUID supplierId);
    Optional<SupplierCatalogItemEntity> findBySupplierIdAndSkuIgnoreCase(UUID supplierId, String sku);
}
