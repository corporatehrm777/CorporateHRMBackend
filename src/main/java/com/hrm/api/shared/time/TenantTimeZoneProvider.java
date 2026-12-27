package com.hrm.api.shared.time;

import java.time.ZoneId;
import java.util.UUID;

/**
 * Port for resolving a tenant's configured time zone. Implemented by the tenants module so the
 * shared kernel never depends on a feature (Dependency Inversion).
 */
public interface TenantTimeZoneProvider {

    ZoneId zoneFor(UUID tenantId);
}
