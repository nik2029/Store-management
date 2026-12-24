package com.storesphere.catalog.repository;

import com.storesphere.catalog.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {
    @Query("""
            SELECT p FROM ProductEntity p
            WHERE p.deletedAt IS NULL
              AND (:categoryId IS NULL OR p.categoryId = :categoryId)
              AND (CAST(:status AS String) IS NULL OR p.status = CAST(:status AS String))
              AND (CAST(:q AS String) IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:q AS String), '%')) OR LOWER(p.brandName) LIKE LOWER(CONCAT('%', CAST(:q AS String), '%')))
            """)
    Page<ProductEntity> search(UUID categoryId, String status, String q, Pageable pageable);

    Optional<ProductEntity> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsBySlugIgnoreCaseAndDeletedAtIsNull(String slug);
}
