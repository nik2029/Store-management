package com.storesphere.orders.repository;

import com.storesphere.orders.entity.OrderProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderProcessedEventRepository extends JpaRepository<OrderProcessedEventEntity, UUID> {
}
