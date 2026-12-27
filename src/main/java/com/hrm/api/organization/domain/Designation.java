package com.hrm.api.organization.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "designations",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "code"}),
    indexes = {
    @Index(name = "ix_designations_tenant_level_title", columnList = "tenant_id, grade_level, title")
})
public class Designation extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "title", nullable = false, length = 150)
    private String title = "";

    @Column(name = "grade_level", nullable = false)
    private int level = 1;

    @Column(name = "description", length = 400)
    private String description = "";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
