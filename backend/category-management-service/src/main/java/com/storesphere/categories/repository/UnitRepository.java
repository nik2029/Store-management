package com.storesphere.categories.repository;

import com.storesphere.categories.entity.UnitEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UnitRepository extends JpaRepository<UnitEntity, UUID> {
    boolean existsByCodeIgnoreCase(String code);
}
