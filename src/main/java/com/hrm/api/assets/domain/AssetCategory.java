package com.hrm.api.assets.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "asset_categories", uniqueConstraints = @UniqueConstraint(name = "ux_asset_categories_code", columnNames = {"tenant_id", "code"}))
public class AssetCategory extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "name", nullable = false, length = 120)
    private String name = "";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
