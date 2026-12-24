package com.storesphere.invoices.repository;

import com.storesphere.invoices.entity.InvoiceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<InvoiceEntity, UUID> {
    Page<InvoiceEntity> findAllByOrderByIssuedAtDesc(Pageable pageable);
    Optional<InvoiceEntity> findByOrderId(UUID orderId);
}
