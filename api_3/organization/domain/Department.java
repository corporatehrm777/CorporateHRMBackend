package com.hrm.api.organization.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(name = "departments",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "code"}),
    indexes = {
    @Index(name = "ix_departments_tenant_name", columnList = "tenant_id, name")
})
public class Department extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "description", length = 400)
    private String description = "";

    @Column(name = "parent_department_id")
    private UUID parentDepartmentId;

    @Column(name = "head_employee_id")
    private UUID headEmployeeId;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public UUID getParentDepartmentId() { return parentDepartmentId; }
    public void setParentDepartmentId(UUID parentDepartmentId) { this.parentDepartmentId = parentDepartmentId; }
    public UUID getHeadEmployeeId() { return headEmployeeId; }
    public void setHeadEmployeeId(UUID headEmployeeId) { this.headEmployeeId = headEmployeeId; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
