package com.storesphere.stores.repository;

import com.storesphere.stores.entity.StoreOperatingHourEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StoreOperatingHourRepository extends JpaRepository<StoreOperatingHourEntity, UUID> {
    List<StoreOperatingHourEntity> findAllByStoreIdOrderByDayOfWeekAsc(UUID storeId);
    void deleteAllByStoreId(UUID storeId);
}
