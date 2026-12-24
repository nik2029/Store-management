package com.storesphere.reporting.repository;

import com.storesphere.reporting.entity.ReportingProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReportingProcessedEventRepository extends JpaRepository<ReportingProcessedEventEntity, UUID> {
}
