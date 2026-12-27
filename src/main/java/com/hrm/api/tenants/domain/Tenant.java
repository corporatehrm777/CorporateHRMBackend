package com.hrm.api.tenants.domain;

import com.hrm.api.shared.domain.AuditableEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "tenants")
public class Tenant extends AuditableEntity {

    @Column(name = "tenant_code", nullable = false, unique = true, length = 32)
    private String tenantCode = "";

    @Column(name = "company_name", nullable = false, length = 200)
    private String companyName = "";

    @Column(name = "legal_name", length = 250)
    private String legalName = "";

    @Column(name = "registration_number", length = 100)
    private String registrationNumber = "";

    @Column(name = "primary_email", nullable = false, length = 200)
    private String primaryEmail = "";

    @Column(name = "phone", length = 32)
    private String phone = "";

    @Column(name = "address", length = 500)
    private String address = "";

    @Column(name = "time_zone_id", nullable = false, length = 64)
    private String timeZoneId = "Asia/Kolkata";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getTenantCode() { return tenantCode; }
    public void setTenantCode(String tenantCode) { this.tenantCode = tenantCode; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getLegalName() { return legalName; }
    public void setLegalName(String legalName) { this.legalName = legalName; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getPrimaryEmail() { return primaryEmail; }
    public void setPrimaryEmail(String primaryEmail) { this.primaryEmail = primaryEmail; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getTimeZoneId() { return timeZoneId; }
    public void setTimeZoneId(String timeZoneId) { this.timeZoneId = timeZoneId; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
