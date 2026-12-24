package com.storesphere.stores.repository;

import com.storesphere.stores.entity.StoreEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface StoreRepository extends JpaRepository<StoreEntity, UUID> {
    Page<StoreEntity> findAllByDeletedAtIsNull(Pageable pageable);
    Page<StoreEntity> findAllByIdInAndDeletedAtIsNull(Collection<UUID> ids, Pageable pageable);
    Optional<StoreEntity> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByStoreCodeIgnoreCaseAndDeletedAtIsNull(String storeCode);
}
