package com.hrm.api.tenants.event;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Published (inside the creating transaction, in the new tenant's scope) after a tenant is provisioned.
 * Other modules seed their own defaults by listening to it, so tenants never depends on them.
 *
 * @param country   the platform default country, used for seeded reference data
 * @param createdOn the tenant-local creation date, used as the effective date of seeded defaults
 */
public record TenantCreatedEvent(UUID tenantId, String tenantCode, String companyName, String country, LocalDate createdOn) {}
