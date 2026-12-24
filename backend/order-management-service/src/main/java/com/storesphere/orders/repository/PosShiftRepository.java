package com.storesphere.orders.repository;

import com.storesphere.orders.entity.PosShiftEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PosShiftRepository extends JpaRepository<PosShiftEntity, UUID> {
    Optional<PosShiftEntity> findByRegisterIdAndStatus(UUID registerId, String status);
    List<PosShiftEntity> findAllByOrderByOpenedAtDesc();
}
