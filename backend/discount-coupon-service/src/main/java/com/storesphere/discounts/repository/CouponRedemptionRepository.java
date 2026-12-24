package com.storesphere.discounts.repository;

import com.storesphere.discounts.entity.CouponRedemptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CouponRedemptionRepository extends JpaRepository<CouponRedemptionEntity, UUID> {
    Optional<CouponRedemptionEntity> findByCouponIdAndOrderId(UUID couponId, UUID orderId);
    List<CouponRedemptionEntity> findAllByOrderIdAndStatus(UUID orderId, String status);
    long countByCouponIdAndCustomerIdAndStatusNot(UUID couponId, UUID customerId, String excludedStatus);
}
