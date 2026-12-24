package com.storesphere.inventory.repository;

import com.storesphere.inventory.entity.StockTransferEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StockTransferRepository extends JpaRepository<StockTransferEntity, UUID> {
    Page<StockTransferEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
