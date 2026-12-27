package com.hrm.api.shifts.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "company_default_shift", indexes = @Index(name = "ix_company_shift_tenant_active", columnList = "tenant_id, is_active"))
public class CompanyDefaultShift extends ShiftAssignmentBase {

    @Override
    public UUID getTargetId() {
        return null;
    }

    @Override
    public void setTargetId(UUID targetId) {
        // the company default has no target
    }
}
