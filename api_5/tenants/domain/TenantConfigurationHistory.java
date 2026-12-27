package com.hrm.api.tenants.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "tenant_configuration_history", indexes = @Index(name = "ix_tenant_config_history_tenant_created", columnList = "tenant_id, created_at_utc"))
public class TenantConfigurationHistory extends TenantScopedEntity {

    @Column(name = "section", nullable = false, length = 100)
    private String section = "";

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(name = "previous_json", nullable = false)
    private String previousJson = "{}";

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(name = "new_json", nullable = false)
    private String newJson = "{}";

    @Column(name = "change_reason", length = 300)
    private String changeReason = "";

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public String getPreviousJson() { return previousJson; }
    public void setPreviousJson(String previousJson) { this.previousJson = previousJson; }
    public String getNewJson() { return newJson; }
    public void setNewJson(String newJson) { this.newJson = newJson; }
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }
}
