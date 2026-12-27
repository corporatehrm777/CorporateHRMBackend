package com.hrm.api.accesscontrol.domain;

import com.hrm.api.shared.domain.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "permissions")
public class Permission extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 120)
    private String code = "";

    @Column(name = "module", nullable = false, length = 80)
    private String module = "";

    @Column(name = "description", length = 300)
    private String description = "";

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
