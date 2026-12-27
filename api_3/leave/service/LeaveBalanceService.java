package com.hrm.api.leave.service;

import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.service.EmployeeAccessScope;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.leave.domain.EmployeeLeaveBalance;
import com.hrm.api.leave.domain.LeaveEnums;
import com.hrm.api.leave.domain.LeaveEnums.LeaveTransactionType;
import com.hrm.api.leave.domain.LeavePolicy;
import com.hrm.api.leave.domain.LeaveTransaction;
import com.hrm.api.leave.domain.LeaveType;
import com.hrm.api.leave.dto.LeaveDtos.AdjustLeaveBalanceRequest;
import com.hrm.api.leave.dto.LeaveDtos.LeaveBalanceDto;
import com.hrm.api.leave.repository.EmployeeLeaveBalanceRepository;
import com.hrm.api.leave.repository.LeaveTransactionRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Leave balances and the immutable leave ledger (BR-010). Balance rows carry an optimistic-lock
 * version, so two concurrent requests can never both spend the same days (the second gets 409).
 *
 * <p>Accrual follows the policy: {@code Annual} credits the full entitlement when the year's row is
 * created, {@code Monthly} credits one twelfth per month from the joining month. Each credit is
 * keyed by its period ("2026" / "2026-04"), so re-running accrual never double-credits. When a
 * year's row is created, up to {@code maxCarryForward} unused days come over from the previous year.
 */
@Service
public class LeaveBalanceService {

    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);

    private final EmployeeLeaveBalanceRepository balanceRepository;
    private final LeaveTransactionRepository transactionRepository;
    private final LeavePolicyService policies;
    private final EmployeeDirectory employees;
    private final EmployeeAccessScope accessScope;
    private final AuditService auditService;

    public LeaveBalanceService(
        EmployeeLeaveBalanceRepository balanceRepository,
        LeaveTransactionRepository transactionRepository,
        LeavePolicyService policies,
        EmployeeDirectory employees,
        EmployeeAccessScope accessScope,
        AuditService auditService
    ) {
        this.balanceRepository = balanceRepository;
        this.transactionRepository = transactionRepository;
        this.policies = policies;
        this.employees = employees;
        this.accessScope = accessScope;
        this.auditService = auditService;
    }

    /** Outcome of bringing one balance up to date. */
    record AccrualOutcome(EmployeeLeaveBalance balance, boolean created, int credits) {}

    /** Onboarding: brings every applicable balance up to date for the joining date (idempotent). */
    @Transactional
    public int provisionDefaultBalances(UUID tenantId, UUID employeeId, int year) {
        employees.findProfile(tenantId, employeeId).ifPresent(profile -> {
            LocalDate asOf = LocalDate.of(year, 1, 1).isAfter(profile.joiningDate()) ? LocalDate.of(year, 1, 1) : profile.joiningDate();
            for (LeaveType type : policies.typesById(tenantId).values()) {
                policies.policyFor(tenantId, type.getId(), profile.employmentType())
                    .ifPresent(policy -> ensureUpToDate(tenantId, employeeId, profile.joiningDate(), policy, asOf));
            }
        });
        return balanceRepository.findByTenantIdAndEmployeeIdAndYear(tenantId, employeeId, year).size();
    }

    /**
     * Balance of {@code year} accrued up to today: the current year up to today, a future year only
     * its first period, a past year in full.
     */
    AccrualOutcome ensureForYear(UUID tenantId, UUID employeeId, LocalDate joiningDate, LeavePolicy policy, int year, LocalDate today) {
        LocalDate asOf = year == today.getYear() ? today
            : year > today.getYear() ? LocalDate.of(year, 1, 1) : LocalDate.of(year, 12, 31);
        return ensureUpToDate(tenantId, employeeId, joiningDate, policy, asOf);
    }

    /** Creates the year's row (with carry-forward and annual credit) and posts due monthly credits. */
    AccrualOutcome ensureUpToDate(UUID tenantId, UUID employeeId, LocalDate joiningDate, LeavePolicy policy, LocalDate asOf) {
        int year = asOf.getYear();
        Optional<EmployeeLeaveBalance> existing = find(tenantId, employeeId, policy.getLeaveTypeId(), year);
        EmployeeLeaveBalance balance = existing.orElseGet(() -> createYear(tenantId, employeeId, policy, year));
        int credits = 0;
        if (policy.getAccrualFrequency() == LeaveEnums.LeaveAccrualFrequency.Annual) {
            credits += credit(tenantId, balance, policy, String.valueOf(year), policy.getAnnualEntitlement(),
                "Annual entitlement for " + year);
        } else {
            BigDecimal monthly = policy.getAnnualEntitlement().divide(MONTHS_PER_YEAR, 2, RoundingMode.HALF_UP);
            YearMonth first = YearMonth.of(year, 1);
            if (joiningDate != null && joiningDate.getYear() == year) {
                first = YearMonth.from(joiningDate);
            }
            for (YearMonth m = first; !m.isAfter(YearMonth.from(asOf)); m = m.plusMonths(1)) {
                credits += credit(tenantId, balance, policy, m.toString(), monthly, "Monthly accrual for " + m);
            }
        }
        return new AccrualOutcome(balance, existing.isEmpty(), credits);
    }

    private EmployeeLeaveBalance createYear(UUID tenantId, UUID employeeId, LeavePolicy policy, int year) {
        BigDecimal carry = find(tenantId, employeeId, policy.getLeaveTypeId(), year - 1)
            .map(previous -> previous.getAvailable().max(BigDecimal.ZERO).min(policy.getMaxCarryForward()))
            .orElse(BigDecimal.ZERO);
        EmployeeLeaveBalance balance = new EmployeeLeaveBalance();
        balance.setTenantId(tenantId);
        balance.setEmployeeId(employeeId);
        balance.setLeaveTypeId(policy.getLeaveTypeId());
        balance.setYear(year);
        balance.setOpeningBalance(carry);
        balanceRepository.save(balance);
        if (carry.signum() > 0) {
            record(tenantId, employeeId, policy.getLeaveTypeId(), null, LeaveTransactionType.CarryForward, carry,
                balance.getAvailable(), "Carried forward from " + (year - 1), null);
        }
        return balance;
    }

    private int credit(UUID tenantId, EmployeeLeaveBalance balance, LeavePolicy policy, String period, BigDecimal days, String note) {
        if (days.signum() <= 0 || transactionRepository.existsByTenantIdAndEmployeeIdAndLeaveTypeIdAndAccrualPeriod(
            tenantId, balance.getEmployeeId(), policy.getLeaveTypeId(), period)) {
            return 0;
        }
        balance.setAccrued(balance.getAccrued().add(days));
        record(tenantId, balance.getEmployeeId(), policy.getLeaveTypeId(), null, LeaveTransactionType.Accrual, days,
            balance.getAvailable(), note, period);
        return 1;
    }

    @Transactional
    public Result<LeaveBalanceDto> adjust(AdjustLeaveBalanceRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (!employees.employeeExists(tenantId, req.employeeId())) {
            return Result.failure(DomainError.notFound("LEV-025", "Employee not found."));
        }
        if (policies.activeType(tenantId, req.leaveTypeId()).isEmpty()) {
            return Result.failure(DomainError.notFound("LEV-005", "Active leave type not found."));
        }
        if (req.days().signum() == 0) {
            return Result.failure(DomainError.validation("LEV-026", "Adjustment days cannot be zero."));
        }
        EmployeeLeaveBalance balance = find(tenantId, req.employeeId(), req.leaveTypeId(), req.year())
            .orElseGet(() -> balanceRepository.save(emptyBalance(tenantId, req.employeeId(), req.leaveTypeId(), req.year())));
        if (balance.getAvailable().add(req.days()).signum() < 0) {
            return Result.failure(DomainError.validation("LEV-027", "Adjustment would make the balance negative."));
        }
        balance.setAdjusted(balance.getAdjusted().add(req.days()));
        record(tenantId, req.employeeId(), req.leaveTypeId(), null, LeaveTransactionType.ManualAdjustment, req.days(),
            balance.getAvailable(), req.reason().trim(), null);
        LeaveBalanceDto dto = toDtos(tenantId, List.of(balance)).getFirst();
        auditService.record(tenantId, "EmployeeLeaveBalance", balance.getId(), "Adjust", null,
            Map.of("days", req.days(), "reason", req.reason().trim()));
        return Result.success(dto);
    }

    @Transactional(readOnly = true)
    public List<LeaveBalanceDto> getBalances(int year) {
        UUID tenantId = TenantContext.requireTenantId();
        VisibleEmployees visible = accessScope.resolve(tenantId, LeaveScopes.ALL, LeaveScopes.TEAM);
        List<EmployeeLeaveBalance> rows = visible.all()
            ? balanceRepository.findByTenantIdAndYear(tenantId, year)
            : visible.ids().isEmpty() ? List.of() : balanceRepository.findByTenantIdAndYearAndEmployeeIdIn(tenantId, year, visible.ids());
        return toDtos(tenantId, rows);
    }

    /** Module API: all balances of a tenant for a year (reports, dashboards). */
    @Transactional(readOnly = true)
    public List<LeaveBalanceDto> balancesForTenant(UUID tenantId, int year) {
        return toDtos(tenantId, balanceRepository.findByTenantIdAndYear(tenantId, year));
    }

    @Transactional(readOnly = true)
    public List<LeaveBalanceDto> balancesForEmployee(UUID tenantId, UUID employeeId, int year) {
        return toDtos(tenantId, balanceRepository.findByTenantIdAndEmployeeIdAndYear(tenantId, employeeId, year));
    }

    Optional<EmployeeLeaveBalance> find(UUID tenantId, UUID employeeId, UUID leaveTypeId, int year) {
        return balanceRepository.findByTenantIdAndEmployeeIdAndLeaveTypeIdAndYear(tenantId, employeeId, leaveTypeId, year);
    }

    /** Balance row for a leave type without a policy (nothing accrues). */
    EmployeeLeaveBalance findOrEmpty(UUID tenantId, UUID employeeId, UUID leaveTypeId, int year) {
        return find(tenantId, employeeId, leaveTypeId, year)
            .orElseGet(() -> balanceRepository.save(emptyBalance(tenantId, employeeId, leaveTypeId, year)));
    }

    void record(UUID tenantId, UUID employeeId, UUID leaveTypeId, UUID applicationId,
                LeaveTransactionType type, BigDecimal days, BigDecimal balanceAfter, String notes, String accrualPeriod) {
        LeaveTransaction tx = new LeaveTransaction();
        tx.setTenantId(tenantId);
        tx.setEmployeeId(employeeId);
        tx.setLeaveTypeId(leaveTypeId);
        tx.setLeaveApplicationId(applicationId);
        tx.setTransactionType(type);
        tx.setDays(days);
        tx.setBalanceAfter(balanceAfter);
        tx.setNotes(notes);
        tx.setAccrualPeriod(accrualPeriod);
        transactionRepository.save(tx);
    }

    private List<LeaveBalanceDto> toDtos(UUID tenantId, List<EmployeeLeaveBalance> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> names = employees.names(tenantId, rows.stream().map(EmployeeLeaveBalance::getEmployeeId).distinct().toList());
        Map<UUID, LeaveType> types = policies.typesById(tenantId);
        return rows.stream().map(b -> {
            LeaveType type = types.get(b.getLeaveTypeId());
            return new LeaveBalanceDto(b.getId(), b.getEmployeeId(), names.getOrDefault(b.getEmployeeId(), ""),
                b.getLeaveTypeId(), type != null ? type.getCode() : "", type != null ? type.getName() : "",
                b.getYear(), b.getOpeningBalance(), b.getAccrued(), b.getUsed(), b.getPending(), b.getAdjusted(), b.getAvailable());
        }).toList();
    }

    private static EmployeeLeaveBalance emptyBalance(UUID tenantId, UUID employeeId, UUID leaveTypeId, int year) {
        EmployeeLeaveBalance balance = new EmployeeLeaveBalance();
        balance.setTenantId(tenantId);
        balance.setEmployeeId(employeeId);
        balance.setLeaveTypeId(leaveTypeId);
        balance.setYear(year);
        return balance;
    }
}
