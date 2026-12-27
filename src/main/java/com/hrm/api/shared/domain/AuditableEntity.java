package com.hrm.api.shared.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * Adds who/when columns populated by Spring Data JPA auditing.
 * The auditor and clock come from {@code shared.persistence.JpaConfig}, so the domain layer
 * has no dependency on the security layer.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity extends BaseEntity {

    @CreatedDate
    @Column(name = "created_at_utc", nullable = false, updatable = false)
    private Instant createdAtUtc;

    @CreatedBy
    @Column(name = "created_by_user_id", updatable = false)
    private UUID createdByUserId;

    @LastModifiedDate
    @Column(name = "updated_at_utc")
    private Instant updatedAtUtc;

    @LastModifiedBy
    @Column(name = "updated_by_user_id")
    private UUID updatedByUserId;

    public Instant getCreatedAtUtc() {
        return createdAtUtc;
    }

    public UUID getCreatedByUserId() {
        return createdByUserId;
    }

    public Instant getUpdatedAtUtc() {
        return updatedAtUtc;
    }

    public UUID getUpdatedByUserId() {
        return updatedByUserId;
    }
}
