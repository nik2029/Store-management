package com.storesphere.audit.repository;

import com.storesphere.audit.entity.AuditLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {
    @Query("""
            SELECT a FROM AuditLogEntity a
            WHERE (:storeId IS NULL OR a.storeId = :storeId)
              AND (CAST(:entityType AS String) IS NULL OR UPPER(a.entityType) = UPPER(CAST(:entityType AS String)))
              AND (CAST(:action AS String) IS NULL OR UPPER(a.action) LIKE UPPER(CONCAT('%', CAST(:action AS String), '%')))
            """)
    Page<AuditLogEntity> search(UUID storeId, String entityType, String action, Pageable pageable);
}
