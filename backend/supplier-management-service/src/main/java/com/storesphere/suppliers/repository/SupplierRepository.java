package com.storesphere.suppliers.repository;

import com.storesphere.suppliers.entity.SupplierEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<SupplierEntity, UUID> {
    Page<SupplierEntity> findAllByDeletedAtIsNull(Pageable pageable);
    Optional<SupplierEntity> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByCodeIgnoreCaseAndDeletedAtIsNull(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SupplierEntity s WHERE s.id = :id AND s.deletedAt IS NULL")
    Optional<SupplierEntity> findByIdForUpdate(UUID id);
}
