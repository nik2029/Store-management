package com.storesphere.discounts.repository;

import com.storesphere.discounts.entity.DiscountProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DiscountProcessedEventRepository extends JpaRepository<DiscountProcessedEventEntity, UUID> {
}
