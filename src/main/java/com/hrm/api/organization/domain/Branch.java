package com.hrm.api.organization.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(name = "branches",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "branch_code"}),
    indexes = {
    @Index(name = "ix_branches_tenant_name", columnList = "tenant_id, name")
})
public class Branch extends TenantScopedEntity {

    @Column(name = "branch_code", nullable = false, length = 32)
    private String branchCode = "";

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "address", length = 400)
    private String address = "";

    @Column(name = "city", nullable = false, length = 100)
    private String city = "";

    @Column(name = "state_id", nullable = false)
    private UUID stateId;

    @Column(name = "postal_code", length = 24)
    private String postalCode = "";

    @Column(name = "phone", length = 32)
    private String phone = "";

    @Column(name = "is_headquarters", nullable = false)
    private boolean isHeadquarters;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public UUID getStateId() { return stateId; }
    public void setStateId(UUID stateId) { this.stateId = stateId; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isHeadquarters() { return isHeadquarters; }
    public void setHeadquarters(boolean headquarters) { isHeadquarters = headquarters; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
