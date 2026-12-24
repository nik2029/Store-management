package com.storesphere.orders.repository;

import com.storesphere.orders.entity.OrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
    Optional<OrderEntity> findByIdempotencyKey(String idempotencyKey);
    Page<OrderEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<OrderEntity> findAllByStoreIdOrderByCreatedAtDesc(UUID storeId, Pageable pageable);
}
