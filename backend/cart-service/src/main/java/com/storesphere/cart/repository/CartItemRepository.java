package com.storesphere.cart.repository;

import com.storesphere.cart.entity.CartItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CartItemRepository extends JpaRepository<CartItemEntity, UUID> {
    List<CartItemEntity> findAllByCartIdOrderByCreatedAtAsc(UUID cartId);
    Optional<CartItemEntity> findByCartIdAndSkuIgnoreCase(UUID cartId, String sku);
    void deleteAllByCartId(UUID cartId);
}
