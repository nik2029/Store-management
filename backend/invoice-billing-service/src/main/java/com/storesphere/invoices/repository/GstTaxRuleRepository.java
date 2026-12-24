package com.storesphere.invoices.repository;

import com.storesphere.invoices.entity.GstTaxRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GstTaxRuleRepository extends JpaRepository<GstTaxRuleEntity, UUID> {
    Optional<GstTaxRuleEntity> findByHsnCode(String hsnCode);
}
