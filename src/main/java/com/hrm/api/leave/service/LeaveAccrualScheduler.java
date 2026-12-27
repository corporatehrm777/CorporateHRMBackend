package com.hrm.api.leave.service;

import com.hrm.api.shared.tenancy.TenantScopeRunner;
import com.hrm.api.tenants.service.TenantQueryService;
import java.util.UUID;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily leave accrual for every active tenant; ShedLock keeps it to one instance. */
@Component
@ConditionalOnProperty(name = "hrm.leave.enable-scheduled-accrual", havingValue = "true")
public class LeaveAccrualScheduler {

    private static final Logger log = LoggerFactory.getLogger(LeaveAccrualScheduler.class);

    private final TenantQueryService tenants;
    private final TenantScopeRunner tenantScope;
    private final LeaveAccrualService accrual;

    public LeaveAccrualScheduler(TenantQueryService tenants, TenantScopeRunner tenantScope, LeaveAccrualService accrual) {
        this.tenants = tenants;
        this.tenantScope = tenantScope;
        this.accrual = accrual;
    }

    @Scheduled(cron = "${hrm.leave.accrual-cron}")
    @SchedulerLock(name = "leaveAccrual", lockAtMostFor = "PT2H", lockAtLeastFor = "PT1M")
    public void runDailyAccrual() {
        for (UUID tenantId : tenants.activeTenantIds()) {
            try {
                var result = tenantScope.asTenant(tenantId, () -> accrual.runForTenant(tenantId));
                log.info("Leave accrual for tenant {}: {} employees, {} new balances, {} credits",
                    tenantId, result.employeesEvaluated(), result.balancesCreated(), result.creditsPosted());
            } catch (RuntimeException ex) {
                log.warn("Leave accrual failed for tenant {}", tenantId, ex);
            }
        }
    }
}
