package com.hrm.api.helpdesk.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "helpdesk_categories", uniqueConstraints = @UniqueConstraint(name = "ux_helpdesk_categories_code", columnNames = {"tenant_id", "code"}))
public class HelpdeskCategory extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "name", nullable = false, length = 120)
    private String name = "";

    /** Resolution target from the moment a ticket is raised. */
    @Column(name = "sla_hours", nullable = false)
    private int slaHours;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getSlaHours() { return slaHours; }
    public void setSlaHours(int slaHours) { this.slaHours = slaHours; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
