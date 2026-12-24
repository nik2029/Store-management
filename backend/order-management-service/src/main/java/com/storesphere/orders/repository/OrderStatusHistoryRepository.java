package com.storesphere.orders.repository;

import com.storesphere.orders.entity.OrderStatusHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistoryEntity, UUID> {
    List<OrderStatusHistoryEntity> findAllByOrderIdOrderByCreatedAtAsc(UUID orderId);
}
