package com.storesphere.customers.repository;

import com.storesphere.customers.entity.CustomerFeedbackEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CustomerFeedbackRepository extends JpaRepository<CustomerFeedbackEntity, UUID> {
    List<CustomerFeedbackEntity> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);
}
