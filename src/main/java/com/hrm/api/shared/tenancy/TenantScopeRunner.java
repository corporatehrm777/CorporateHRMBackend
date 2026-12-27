package com.hrm.api.shared.tenancy;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.UUID;
import java.util.function.Supplier;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

/**
 * Runs work in an explicit tenant scope (or platform-wide system scope) and restores the caller's
 * scope afterwards, including the Hibernate tenant filter on the current session.
 */
@Component
public class TenantScopeRunner {

    @PersistenceContext
    private EntityManager entityManager;

    public <T> T asSystem(Supplier<T> work) {
        return run(null, true, work);
    }

    public <T> T asTenant(UUID tenantId, Supplier<T> work) {
        return run(tenantId, false, work);
    }

    private <T> T run(UUID tenantId, boolean system, Supplier<T> work) {
        TenantContext.Snapshot previous = TenantContext.snapshot();
        TenantContext.setTenant(tenantId, system);
        Session session = entityManager.unwrap(Session.class);
        TenantFilterSupport.apply(session);
        try {
            return work.get();
        } finally {
            TenantContext.restore(previous);
            TenantFilterSupport.apply(session);
        }
    }
}
