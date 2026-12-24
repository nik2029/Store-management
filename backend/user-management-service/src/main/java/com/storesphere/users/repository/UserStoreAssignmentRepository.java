package com.storesphere.users.repository;

import com.storesphere.users.entity.UserStoreAssignmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserStoreAssignmentRepository extends JpaRepository<UserStoreAssignmentEntity, UUID> {
    List<UserStoreAssignmentEntity> findAllByUserId(UUID userId);
    void deleteAllByUserId(UUID userId);
}
