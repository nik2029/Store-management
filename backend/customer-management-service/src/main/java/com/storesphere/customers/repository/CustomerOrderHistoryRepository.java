package com.storesphere.customers.repository;

import com.storesphere.customers.entity.CustomerOrderHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerOrderHistoryRepository extends JpaRepository<CustomerOrderHistoryEntity, UUID> {
    List<CustomerOrderHistoryEntity> findAllByCustomerIdOrderByOrderedAtDesc(UUID customerId);
    Optional<CustomerOrderHistoryEntity> findByOrderId(UUID orderId);
}
