package com.hrm.api.shared.tenancy;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreRemove;
import jakarta.persistence.PreUpdate;
import java.util.UUID;

public class TenantEntityListener {

    @PrePersist
    public void onPrePersist(Object target) {
        if (!(target instanceof TenantScopedEntity entity)) {
            return;
        }
        UUID activeTenant = TenantContext.getTenantId();
        if (entity.getTenantId() == null) {
            if (activeTenant == null) {
                throw new SecurityException("Cannot create tenant-scoped record without an active TenantId.");
            }
            entity.setTenantId(activeTenant);
        } else if (!TenantContext.isSystemScope() && activeTenant != null && !activeTenant.equals(entity.getTenantId())) {
            throw new SecurityException("Cross-tenant record creation is forbidden (TEN-009).");
        }
    }

    @PreUpdate
    @PreRemove
    public void onPreModify(Object target) {
        if (!(target instanceof TenantScopedEntity entity)) {
            return;
        }
        if (TenantContext.isSystemScope()) {
            return;
        }
        UUID activeTenant = TenantContext.getTenantId();
        if (activeTenant != null && !activeTenant.equals(entity.getTenantId())) {
            throw new SecurityException("Cross-tenant record modification is forbidden (TEN-009).");
        }
    }
}
