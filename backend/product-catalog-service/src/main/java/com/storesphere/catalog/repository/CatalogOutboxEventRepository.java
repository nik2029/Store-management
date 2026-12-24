package com.storesphere.catalog.repository;

import com.storesphere.catalog.entity.CatalogOutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CatalogOutboxEventRepository extends JpaRepository<CatalogOutboxEventEntity, UUID> {
}
