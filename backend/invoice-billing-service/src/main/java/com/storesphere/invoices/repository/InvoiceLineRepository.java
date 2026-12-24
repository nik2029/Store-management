package com.storesphere.invoices.repository;

import com.storesphere.invoices.entity.InvoiceLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InvoiceLineRepository extends JpaRepository<InvoiceLineEntity, UUID> {
    List<InvoiceLineEntity> findAllByInvoiceId(UUID invoiceId);
}
