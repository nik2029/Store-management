package com.storesphere.categories.repository;

import com.storesphere.categories.entity.BrandEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BrandRepository extends JpaRepository<BrandEntity, UUID> {
    List<BrandEntity> findAllByDeletedAtIsNullOrderByNameAsc();
    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(String name);
}
