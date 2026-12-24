package com.storesphere.users.entity;

import com.storesphere.common.persistence.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(name = "user_store_assignments", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "store_id"})
})
public class UserStoreAssignmentEntity extends BaseAuditableEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "role_code", nullable = false, length = 50)
    private String roleCode;

    @Column(name = "is_primary", nullable = false)
    private boolean primaryStore = false;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getStoreId() { return storeId; }
    public void setStoreId(UUID storeId) { this.storeId = storeId; }
    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public boolean isPrimaryStore() { return primaryStore; }
    public void setPrimaryStore(boolean primaryStore) { this.primaryStore = primaryStore; }
}
