package com.storesphere.categories.repository;

import com.storesphere.categories.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<CategoryEntity, UUID> {
    List<CategoryEntity> findAllByDeletedAtIsNullOrderByDisplayOrderAscNameAsc();
    Optional<CategoryEntity> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsBySlugIgnoreCaseAndDeletedAtIsNull(String slug);
}
