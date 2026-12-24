package com.storesphere.invoices.repository;

import com.storesphere.invoices.entity.CreditDebitNoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CreditDebitNoteRepository extends JpaRepository<CreditDebitNoteEntity, UUID> {
    List<CreditDebitNoteEntity> findAllByInvoiceIdOrderByCreatedAtDesc(UUID invoiceId);
}
