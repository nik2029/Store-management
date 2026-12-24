package com.storesphere.invoices.repository;

import com.storesphere.invoices.entity.InvoiceSequenceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface InvoiceSequenceRepository extends JpaRepository<InvoiceSequenceEntity, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM InvoiceSequenceEntity s WHERE s.sequenceKey = :key")
    Optional<InvoiceSequenceEntity> findByKeyForUpdate(String key);
}
