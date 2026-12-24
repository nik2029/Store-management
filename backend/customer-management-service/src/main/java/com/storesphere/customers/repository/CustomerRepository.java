package com.storesphere.customers.repository;

import com.storesphere.customers.entity.CustomerEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<CustomerEntity, UUID> {
    Page<CustomerEntity> findAllByDeletedAtIsNull(Pageable pageable);
    Optional<CustomerEntity> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);
}
