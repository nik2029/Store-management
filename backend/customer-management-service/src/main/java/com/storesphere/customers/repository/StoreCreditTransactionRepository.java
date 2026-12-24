package com.storesphere.customers.repository;

import com.storesphere.customers.entity.StoreCreditTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StoreCreditTransactionRepository extends JpaRepository<StoreCreditTransactionEntity, UUID> {
    List<StoreCreditTransactionEntity> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);
}
