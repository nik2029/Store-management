package com.storesphere.audit.repository;

import com.storesphere.audit.entity.AuditProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditProcessedEventRepository extends JpaRepository<AuditProcessedEventEntity, UUID> {
}
