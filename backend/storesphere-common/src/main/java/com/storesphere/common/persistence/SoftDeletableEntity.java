package com.storesphere.common.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import java.time.Instant;
import java.util.UUID;

/**
 * Extends BaseAuditableEntity with soft-delete metadata to preserve historical financial/invoice references.
 */
@MappedSuperclass
public abstract class SoftDeletableEntity extends BaseAuditableEntity {

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by")
    private UUID deletedBy;

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void markDeleted(UUID actorId) {
        if (this.deletedAt == null) {
            this.deletedAt = Instant.now();
            this.deletedBy = actorId;
        }
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public UUID getDeletedBy() {
        return deletedBy;
    }
}
