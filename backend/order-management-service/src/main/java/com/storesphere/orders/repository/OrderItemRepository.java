package com.storesphere.orders.repository;

import com.storesphere.orders.entity.OrderItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderItemRepository extends JpaRepository<OrderItemEntity, UUID> {
    List<OrderItemEntity> findAllByOrderId(UUID orderId);
    Optional<OrderItemEntity> findByOrderIdAndSkuIgnoreCase(UUID orderId, String sku);
}
