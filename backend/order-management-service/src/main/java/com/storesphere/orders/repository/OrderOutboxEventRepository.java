package com.storesphere.orders.repository;

import com.storesphere.orders.entity.OrderOutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderOutboxEventRepository extends JpaRepository<OrderOutboxEventEntity, UUID> {
}
