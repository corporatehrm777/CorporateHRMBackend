package com.hrm.api.payroll.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "salary_structures", uniqueConstraints = @UniqueConstraint(name = "ux_salary_structures_code", columnNames = {"tenant_id", "code"}))
public class SalaryStructure extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "description", length = 400)
    private String description = "";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
