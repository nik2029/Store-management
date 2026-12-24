package com.storesphere.suppliers.repository;

import com.storesphere.suppliers.entity.SupplierProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SupplierProcessedEventRepository extends JpaRepository<SupplierProcessedEventEntity, UUID> {
}
