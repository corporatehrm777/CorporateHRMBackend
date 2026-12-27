package com.hrm.api.organization.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "states",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "code"}),
    indexes = {
    @Index(name = "ix_states_tenant_name", columnList = "tenant_id, name")
})
public class State extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 16)
    private String code = "";

    @Column(name = "name", nullable = false, length = 120)
    private String name = "";

    @Column(name = "country", nullable = false, length = 80)
    private String country = "India";

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
}
