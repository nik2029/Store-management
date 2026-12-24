package com.storesphere.invoices.repository;

import com.storesphere.invoices.entity.InvoiceProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InvoiceProcessedEventRepository extends JpaRepository<InvoiceProcessedEventEntity, UUID> {
}
