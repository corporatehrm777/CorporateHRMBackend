package com.hrm.api.shared.time;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Tenant-aware "now" and "today": business dates are always evaluated in the tenant's time zone. */
@Component
public class TenantClock {

    private final Clock clock;
    private final ObjectProvider<TenantTimeZoneProvider> zoneProvider;

    public TenantClock(Clock clock, ObjectProvider<TenantTimeZoneProvider> zoneProvider) {
        this.clock = clock;
        this.zoneProvider = zoneProvider;
    }

    public Instant now() {
        return clock.instant();
    }

    public ZoneId zone(UUID tenantId) {
        TenantTimeZoneProvider provider = zoneProvider.getIfAvailable();
        if (tenantId == null || provider == null) {
            return ZoneOffset.UTC;
        }
        return provider.zoneFor(tenantId);
    }

    public LocalDate today(UUID tenantId) {
        return LocalDate.ofInstant(clock.instant(), zone(tenantId));
    }
}
