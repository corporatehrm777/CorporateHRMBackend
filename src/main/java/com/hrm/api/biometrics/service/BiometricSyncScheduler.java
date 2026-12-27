package com.hrm.api.biometrics.service;

import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.tenants.service.TenantQueryService;
import java.util.UUID;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodic vendor sync. ShedLock guarantees a single runner across all application instances. */
@Component
@ConditionalOnProperty(name = "hrm.biometrics.enable-scheduled-sync", havingValue = "true")
public class BiometricSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(BiometricSyncScheduler.class);

    private final TenantQueryService tenants;
    private final BiometricSyncService syncService;

    public BiometricSyncScheduler(TenantQueryService tenants, BiometricSyncService syncService) {
        this.tenants = tenants;
        this.syncService = syncService;
    }

    @Scheduled(fixedDelayString = "${hrm.biometrics.sync-interval}", initialDelayString = "PT1M")
    @SchedulerLock(name = "biometricScheduledSync", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void runScheduledSync() {
        for (UUID tenantId : tenants.activeTenantIds()) {
            TenantContext.setTenant(tenantId, false);
            try {
                int runs = syncService.runScheduledSyncForCurrentTenant();
                log.debug("Scheduled biometric sync for tenant {} executed {} configuration(s)", tenantId, runs);
            } catch (RuntimeException ex) {
                log.warn("Scheduled biometric sync failed for tenant {}", tenantId, ex);
            } finally {
                TenantContext.clear();
            }
        }
    }
}
