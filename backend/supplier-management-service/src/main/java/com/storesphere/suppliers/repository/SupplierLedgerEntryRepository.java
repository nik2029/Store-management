package com.storesphere.suppliers.repository;

import com.storesphere.suppliers.entity.SupplierLedgerEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupplierLedgerEntryRepository extends JpaRepository<SupplierLedgerEntryEntity, UUID> {
    List<SupplierLedgerEntryEntity> findAllBySupplierIdOrderByCreatedAtDesc(UUID supplierId);
}
