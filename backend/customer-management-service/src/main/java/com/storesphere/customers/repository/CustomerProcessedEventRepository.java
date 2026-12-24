package com.storesphere.customers.repository;

import com.storesphere.customers.entity.CustomerProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CustomerProcessedEventRepository extends JpaRepository<CustomerProcessedEventEntity, UUID> {
}
