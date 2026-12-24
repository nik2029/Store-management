package com.storesphere.discounts.repository;

import com.storesphere.discounts.entity.PromotionRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PromotionRuleRepository extends JpaRepository<PromotionRuleEntity, UUID> {
    List<PromotionRuleEntity> findAllByActiveTrue();
}
