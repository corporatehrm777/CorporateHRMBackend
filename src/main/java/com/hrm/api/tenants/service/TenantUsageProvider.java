package com.hrm.api.tenants.service;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Service Provider Interface: features contribute per-tenant usage counts for the platform console
 * without the tenants module depending on them (Dependency Inversion, Open/Closed).
 */
public interface TenantUsageProvider {

    String ACTIVE_EMPLOYEES = "activeEmployees";
    String BRANCHES = "branches";
    String BIOMETRIC_SYNC_FAILURES_24H = "biometricSyncFailures24h";

    /** One of the metric constants above. */
    String metric();

    /** Count per tenant for the given tenants; tenants without data may be absent. */
    Map<UUID, Long> countByTenant(Collection<UUID> tenantIds);
}
