package com.hrm.api.leave.service;

import com.hrm.api.employees.domain.EmployeeEnums.EmploymentStatus;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.leave.domain.LeaveType;
import com.hrm.api.leave.dto.LeaveDtos.AccrualRunResultDto;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Brings every active employee's balances up to date (accrual, carry-forward). Idempotent. */
@Service
public class LeaveAccrualService {

    private static final Set<EmploymentStatus> ACCRUING = EnumSet.of(EmploymentStatus.Active, EmploymentStatus.OnNotice);

    private final LeaveBalanceService balances;
    private final LeavePolicyService policies;
    private final EmployeeDirectory employees;
    private final AuditService auditService;
    private final TenantClock clock;

    public LeaveAccrualService(LeaveBalanceService balances, LeavePolicyService policies, EmployeeDirectory employees,
                               AuditService auditService, TenantClock clock) {
        this.balances = balances;
        this.policies = policies;
        this.employees = employees;
        this.auditService = auditService;
        this.clock = clock;
    }

    /** Manual run for the current tenant; {@code asOf} defaults to today and cannot be in the future. */
    @Transactional
    public AccrualRunResultDto runForCurrentTenant(LocalDate asOf) {
        UUID tenantId = TenantContext.requireTenantId();
        LocalDate today = clock.today(tenantId);
        AccrualRunResultDto result = run(tenantId, asOf == null || asOf.isAfter(today) ? today : asOf);
        auditService.record(tenantId, "LeaveAccrual", tenantId, "Run", null, result);
        return result;
    }

    @Transactional
    public AccrualRunResultDto runForTenant(UUID tenantId) {
        return run(tenantId, clock.today(tenantId));
    }

    private AccrualRunResultDto run(UUID tenantId, LocalDate asOf) {
        int evaluated = 0;
        int created = 0;
        int credits = 0;
        for (EmployeeProfileView p : employees.profiles(tenantId, null, null)) {
            if (!ACCRUING.contains(p.employmentStatus()) || p.joiningDate() == null || p.joiningDate().isAfter(asOf)) {
                continue;
            }
            evaluated++;
            for (LeaveType type : policies.typesById(tenantId).values()) {
                if (!type.isActive()) {
                    continue;
                }
                var policy = policies.policyFor(tenantId, type.getId(), p.employmentType());
                if (policy.isEmpty()) {
                    continue;
                }
                LeaveBalanceService.AccrualOutcome outcome = balances.ensureUpToDate(tenantId, p.id(), p.joiningDate(), policy.get(), asOf);
                created += outcome.created() ? 1 : 0;
                credits += outcome.credits();
            }
        }
        return new AccrualRunResultDto(asOf, evaluated, created, credits);
    }
}
