package com.storesphere.suppliers.repository;

import com.storesphere.suppliers.entity.SupplierPaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPaymentEntity, UUID> {
    List<SupplierPaymentEntity> findAllBySupplierIdOrderByPaidAtDesc(UUID supplierId);
}
