package com.hrm.api.shared.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.Hibernate;

/**
 * Root of every persistent entity.
 *
 * <p>The identifier is assigned on construction so aggregates can reference each other before flush.
 * The {@code row_version} column gives optimistic locking (lost-update protection) and lets Spring Data
 * detect new entities ({@code rowVersion == null}), so {@code save()} issues a plain INSERT instead of
 * SELECT + INSERT.
 */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Version
    @Column(name = "row_version")
    private Long rowVersion;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Long getRowVersion() {
        return rowVersion;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BaseEntity that) || Hibernate.getClass(this) != Hibernate.getClass(that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
