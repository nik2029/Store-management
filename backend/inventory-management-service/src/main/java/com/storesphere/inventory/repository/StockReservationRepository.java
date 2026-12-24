package com.storesphere.inventory.repository;

import com.storesphere.inventory.entity.StockReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StockReservationRepository extends JpaRepository<StockReservationEntity, UUID> {
    List<StockReservationEntity> findAllByIdempotencyKey(String idempotencyKey);
    List<StockReservationEntity> findAllByOrderIdAndStatus(UUID orderId, StockReservationEntity.ReservationStatus status);
    List<StockReservationEntity> findAllByStatusAndExpiresAtBefore(StockReservationEntity.ReservationStatus status, Instant cutoff);
}
