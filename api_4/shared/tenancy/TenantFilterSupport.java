package com.hrm.api.shared.tenancy;

import java.util.UUID;
import org.hibernate.Session;

/** Applies the current {@link TenantContext} to a Hibernate session's {@code tenantFilter}. */
public final class TenantFilterSupport {

    public static final String FILTER_NAME = "tenantFilter";
    private static final UUID IMPOSSIBLE_TENANT = new UUID(0L, 0L);

    private TenantFilterSupport() {}

    public static void apply(Session session) {
        if (TenantContext.isSystemScope()) {
            session.disableFilter(FILTER_NAME);
            return;
        }
        UUID tenantId = TenantContext.getTenantId();
        session.enableFilter(FILTER_NAME).setParameter("tenantId", tenantId != null ? tenantId : IMPOSSIBLE_TENANT);
    }
}
