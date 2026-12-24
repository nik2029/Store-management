package com.storesphere.reporting.repository;

import com.storesphere.reporting.entity.SalesDailyProjectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SalesDailyProjectionRepository extends JpaRepository<SalesDailyProjectionEntity, UUID> {
    Optional<SalesDailyProjectionEntity> findByReportDateAndStoreId(LocalDate reportDate, UUID storeId);
    List<SalesDailyProjectionEntity> findAllByOrderByReportDateDesc();
    List<SalesDailyProjectionEntity> findAllByStoreIdOrderByReportDateDesc(UUID storeId);
}
