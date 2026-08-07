package com.thdc.sems.domain.common.model;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Base entity with soft delete capability.
 * Entities extending this class support logical deletion.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Getter
@Setter
@MappedSuperclass
public abstract class SoftDeletable extends BaseEntity {

    @Column(name = "is_deleted", nullable = false)
    protected Boolean deleted = false;

    @Column(name = "deleted_at")
    protected LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 100)
    protected String deletedBy;

    /**
     * Soft deletes the entity.
     *
     * @param deletedBy the user performing the deletion
     */
    public void softDelete(String deletedBy) {
        this.deleted = true;
        this.deletedAt = LocalDateTime.now();
        this.deletedBy = deletedBy;
    }

    /**
     * Restores a soft-deleted entity.
     */
    public void restore() {
        this.deleted = false;
        this.deletedAt = null;
        this.deletedBy = null;
    }
}
