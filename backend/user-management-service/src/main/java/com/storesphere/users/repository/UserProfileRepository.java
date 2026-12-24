package com.storesphere.users.repository;

import com.storesphere.users.entity.UserProfileEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository extends JpaRepository<UserProfileEntity, UUID> {
    Page<UserProfileEntity> findAllByDeletedAtIsNull(Pageable pageable);
    Optional<UserProfileEntity> findByIdAndDeletedAtIsNull(UUID id);
    Optional<UserProfileEntity> findByAuthUserIdAndDeletedAtIsNull(UUID authUserId);
    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);
}
