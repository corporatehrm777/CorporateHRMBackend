package com.hrm.api.leave.service;

import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.service.EmployeeAccessScope;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.leave.domain.EmployeeLeaveBalance;
import com.hrm.api.leave.domain.LeaveApplication;
import com.hrm.api.leave.domain.LeaveApproval;
import com.hrm.api.leave.domain.LeaveEnums;
import com.hrm.api.leave.domain.LeaveEnums.LeaveApplicationStatus;
import com.hrm.api.leave.domain.LeavePolicy;
import com.hrm.api.leave.domain.LeaveTransaction;
import com.hrm.api.leave.domain.LeaveType;
import com.hrm.api.leave.dto.LeaveDtos.ApplyLeaveRequest;
import com.hrm.api.leave.dto.LeaveDtos.DecideLeaveRequest;
import com.hrm.api.leave.dto.LeaveDtos.LeaveApplicationDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveApprovalDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveTransactionDto;
import com.hrm.api.leave.event.LeaveApprovedEvent;
import com.hrm.api.leave.event.LeaveCancelledEvent;
import com.hrm.api.leave.repository.LeaveApplicationRepository;
import com.hrm.api.leave.repository.LeaveApprovalRepository;
import com.hrm.api.leave.repository.LeaveTransactionRepository;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftSubject;
import com.hrm.api.tenants.service.TenantQueryService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Leave application workflow: apply -> (manager) -> (HR) -> approved / rejected / cancelled.
 * Balance holds and debits are written to the ledger; attendance reacts to published events.
 */
@Service
public class LeaveApplicationService {

    static final Set<LeaveApplicationStatus> ACTIVE_STATUSES =
        Set.of(LeaveApplicationStatus.PendingManager, LeaveApplicationStatus.PendingHr, LeaveApplicationStatus.Approved);

    private final LeaveApplicationRepository applicationRepository;
    private final LeaveApprovalRepository approvalRepository;
    private final LeaveTransactionRepository transactionRepository;
    private final LeavePolicyService policies;
    private final LeaveBalanceService balances;
    private final EmployeeDirectory employees;
    private final EmployeeAccessScope accessScope;
    private final OrganizationDirectory organization;
    private final NotificationService notifications;
    private final ApplicationEventPublisher events;
    private final AuditService auditService;
    private final TenantClock clock;
    private final LeaveDayCalculator dayCalculator;
    private final TenantQueryService tenants;
    private final UserAccountService users;
    private final int workflowListLimit;

    public LeaveApplicationService(
        LeaveApplicationRepository applicationRepository,
        LeaveApprovalRepository approvalRepository,
        LeaveTransactionRepository transactionRepository,
        LeavePolicyService policies,
        LeaveBalanceService balances,
        EmployeeDirectory employees,
        EmployeeAccessScope accessScope,
        OrganizationDirectory organization,
        NotificationService notifications,
        ApplicationEventPublisher events,
        AuditService auditService,
        TenantClock clock,
        LeaveDayCalculator dayCalculator,
        TenantQueryService tenants,
        UserAccountService users,
        HrmProperties properties
    ) {
        this.applicationRepository = applicationRepository;
        this.approvalRepository = approvalRepository;
        this.transactionRepository = transactionRepository;
        this.policies = policies;
        this.balances = balances;
        this.employees = employees;
        this.accessScope = accessScope;
        this.organization = organization;
        this.notifications = notifications;
        this.events = events;
        this.auditService = auditService;
        this.clock = clock;
        this.dayCalculator = dayCalculator;
        this.tenants = tenants;
        this.users = users;
        this.workflowListLimit = properties.limits().workflowListLimit();
    }

    /** Policy approval chain, or the company default when the policy leaves it open (PND-009). */
    LeaveEnums.LeaveApprovalLevels approvalLevels(UUID tenantId, LeavePolicy policy) {
        if (policy != null && policy.getApprovalLevels() != null) {
            return policy.getApprovalLevels();
        }
        return tenants.settingsFor(tenantId).requireHrApprovalForLeave()
            ? LeaveEnums.LeaveApprovalLevels.ManagerThenHr
            : LeaveEnums.LeaveApprovalLevels.ManagerOnly;
    }

    @Transactional(readOnly = true)
    public List<LeaveApplicationDto> getApplications() {
        UUID tenantId = TenantContext.requireTenantId();
        VisibleEmployees visible = accessScope.resolve(tenantId, LeaveScopes.ALL, LeaveScopes.TEAM);
        List<LeaveApplication> apps = visible.all()
            ? applicationRepository.findByTenantIdOrderByAppliedAtUtcDesc(
                tenantId, PageRequest.of(0, workflowListLimit))
            : visible.ids().isEmpty() ? List.of() : applicationRepository.findByTenantIdAndEmployeeIdInOrderByAppliedAtUtcDesc(
                tenantId, visible.ids(), PageRequest.of(0, workflowListLimit));
        return toDtos(tenantId, apps);
    }

    /** Approval trail of one application, visible to whoever may see the application itself. */
    @Transactional(readOnly = true)
    public Result<List<LeaveApprovalDto>> getApprovals(UUID applicationId) {
        UUID tenantId = TenantContext.requireTenantId();
        LeaveApplication app = applicationRepository.findByIdAndTenantId(applicationId, tenantId).orElse(null);
        if (app == null || !accessScope.resolve(tenantId, LeaveScopes.ALL, LeaveScopes.TEAM).canSee(app.getEmployeeId())) {
            return Result.failure(DomainError.notFound("LEV-029", "Leave application not found."));
        }
        List<LeaveApproval> approvals = approvalRepository.findByTenantIdAndLeaveApplicationIdOrderByDecidedAtUtcAsc(tenantId, applicationId);
        Map<UUID, String> names = users.displayNames(approvals.stream().map(LeaveApproval::getApproverUserId).toList());
        return Result.success(approvals.stream().map(a -> new LeaveApprovalDto(a.getId(), a.getApprovalLevel(), a.getApproverUserId(),
            names.getOrDefault(a.getApproverUserId(), ""), a.getDecision(), a.getComments(), a.getDecidedAtUtc())).toList());
    }

    @Transactional(readOnly = true)
    public List<LeaveTransactionDto> getTransactions() {
        UUID tenantId = TenantContext.requireTenantId();
        VisibleEmployees visible = accessScope.resolve(tenantId, LeaveScopes.ALL, LeaveScopes.TEAM);
        List<LeaveTransaction> txns = visible.all()
            ? transactionRepository.findByTenantIdOrderByCreatedAtUtcDesc(
                tenantId, PageRequest.of(0, workflowListLimit))
            : visible.ids().isEmpty() ? List.of() : transactionRepository.findByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(
                tenantId, visible.ids(), PageRequest.of(0, workflowListLimit));
        return txns.stream().map(t -> new LeaveTransactionDto(t.getId(), t.getEmployeeId(), t.getLeaveTypeId(),
            t.getLeaveApplicationId(), t.getTransactionType(), t.getDays(), t.getBalanceAfter(), t.getNotes(), t.getCreatedAtUtc())).toList();
    }

    @Transactional
    public Result<LeaveApplicationDto> applyLeave(ApplyLeaveRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        if (employeeId == null) {
            return Result.failure(DomainError.forbidden("LEV-003", "Only users linked to an employee profile can apply for leave."));
        }
        EmployeeProfileView employee = employees.findProfile(tenantId, employeeId).orElse(null);
        if (employee == null) {
            return Result.failure(DomainError.notFound("LEV-004", "Employee profile not found."));
        }
        LeaveType type = policies.activeType(tenantId, req.leaveTypeId()).orElse(null);
        if (type == null) {
            return Result.failure(DomainError.notFound("LEV-005", "Active leave type not found."));
        }
        LocalDate from = req.fromDate();
        LocalDate to = req.isHalfDay() ? from : req.toDate();
        if (to.isBefore(from)) {
            return Result.failure(DomainError.validation("LEV-006", "To date cannot precede from date."));
        }
        if (from.getYear() != to.getYear()) {
            return Result.failure(DomainError.validation("LEV-021", "Leave cannot span calendar years; submit one application per year."));
        }
        LeavePolicy policy = policies.policyFor(tenantId, type.getId(), employee.employmentType()).orElse(null);
        if (policy != null) {
            if (req.isHalfDay() && !policy.isAllowHalfDay()) {
                return Result.failure(DomainError.validation("LEV-007", "Half-day leave is not enabled for this leave type."));
            }
            if (policy.isRequireConfirmedProbation() && employee.probationStatus() == EmployeeEnums.ProbationStatus.OnProbation) {
                return Result.failure(DomainError.validation("LEV-008", "Employees on probation are not eligible for this leave type."));
            }
            if (policy.getMinNoticeDays() > 0 && from.isBefore(clock.today(tenantId).plusDays(policy.getMinNoticeDays()))) {
                return Result.failure(DomainError.validation("LEV-022",
                    "This leave type requires at least " + policy.getMinNoticeDays() + " day(s) notice."));
            }
        }
        if (type.isRequiresDocument() && (req.supportingDocumentName() == null || req.supportingDocumentName().isBlank())) {
            return Result.failure(DomainError.validation("LEV-009", "Supporting document is required for this leave type."));
        }
        if (!applicationRepository.findByTenantIdAndEmployeeIdAndStatusInAndToDateGreaterThanEqualAndFromDateLessThanEqual(
            tenantId, employeeId, ACTIVE_STATUSES, from, to).isEmpty()) {
            return Result.failure(DomainError.conflict("LEV-010", "Overlapping active leave application already exists for these dates."));
        }

        boolean countWeeklyOffs = policy != null && policy.isCountWeeklyOffsAsLeave();
        boolean countHolidays = policy != null && policy.isCountHolidaysAsLeave();
        BigDecimal days = dayCalculator.chargeableDays(tenantId,
            new ShiftSubject(employeeId, employee.departmentId(), employee.branchId()), from, to, req.isHalfDay(), countWeeklyOffs, countHolidays);
        if (days.signum() == 0) {
            return Result.failure(DomainError.validation("LEV-028", "The selected dates are weekly offs or holidays; no leave is needed."));
        }
        EmployeeLeaveBalance balance = policy != null
            ? balances.ensureForYear(tenantId, employeeId, employee.joiningDate(), policy, from.getYear(), clock.today(tenantId)).balance()
            : balances.findOrEmpty(tenantId, employeeId, type.getId(), from.getYear());
        boolean allowNegative = policy != null && policy.isAllowNegativeBalance();
        if (type.isPaid() && !allowNegative && balance.getAvailable().compareTo(days) < 0) {
            return Result.failure(DomainError.validation("LEV-011", "Insufficient leave balance. Available: " + balance.getAvailable() + " days."));
        }

        LeaveEnums.LeaveApprovalLevels levels = approvalLevels(tenantId, policy);
        boolean managerStage = levels != LeaveEnums.LeaveApprovalLevels.HrOnly && employee.reportingManagerId() != null;
        LeaveApplication app = new LeaveApplication();
        app.setTenantId(tenantId);
        app.setEmployeeId(employeeId);
        app.setLeaveTypeId(type.getId());
        app.setFromDate(from);
        app.setToDate(to);
        app.setTotalDays(days);
        app.setHalfDay(req.isHalfDay());
        app.setCountsWeeklyOffs(countWeeklyOffs);
        app.setCountsHolidays(countHolidays);
        app.setReason(req.reason().trim());
        app.setSupportingDocumentName(req.supportingDocumentName());
        app.setStatus(managerStage ? LeaveApplicationStatus.PendingManager : LeaveApplicationStatus.PendingHr);
        app.setAppliedAtUtc(clock.now());
        applicationRepository.save(app);

        balance.setPending(balance.getPending().add(days));
        balances.record(tenantId, employeeId, type.getId(), app.getId(), LeaveEnums.LeaveTransactionType.Hold, days,
            balance.getAvailable(), "Leave hold placed for " + from + " to " + to, null);
        String summary = employee.fullName() + " requested " + days + " day(s) of " + type.getName() + " from " + from + " to " + to + ".";
        if (managerStage) {
            notifications.notifyEmployee(tenantId, employee.reportingManagerId(), NotificationEventType.LeaveSubmitted,
                "Leave approval required: " + employee.fullName(), summary, "LeaveApplication", app.getId().toString());
        } else {
            notifications.notifyPermissionHolders(tenantId, PermissionsCatalog.Leave.APPROVE_HR, NotificationEventType.LeaveSubmitted,
                "Leave approval required: " + employee.fullName(), summary, "LeaveApplication", app.getId().toString());
        }
        auditService.record(tenantId, "LeaveApplication", app.getId(), "Apply", null, Map.of("days", days, "status", app.getStatus()));
        return Result.success(toDtos(tenantId, List.of(app)).getFirst());
    }

    @Transactional
    public Result<LeaveApplicationDto> decideLeave(UUID applicationId, DecideLeaveRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        LeaveApplication app = applicationRepository.findByIdAndTenantId(applicationId, tenantId).orElse(null);
        if (app == null) {
            return Result.failure(DomainError.notFound("LEV-012", "Leave application not found."));
        }
        UUID me = CurrentUser.getEmployeeIdOrNull();
        if (app.getEmployeeId().equals(me)) {
            return Result.failure(DomainError.forbidden("LEV-013", "You cannot approve or reject your own leave application."));
        }
        if (app.getStatus() != LeaveApplicationStatus.PendingManager && app.getStatus() != LeaveApplicationStatus.PendingHr) {
            return Result.failure(DomainError.validation("LEV-014", "Leave application is not awaiting a decision."));
        }
        boolean isHr = CurrentUser.hasPermission(PermissionsCatalog.Leave.APPROVE_HR);
        boolean isApplicantsManager = CurrentUser.hasPermission(PermissionsCatalog.Leave.APPROVE_TEAM)
            && employees.isDirectReport(tenantId, me, app.getEmployeeId());
        if (app.getStatus() == LeaveApplicationStatus.PendingHr && !isHr) {
            return Result.failure(DomainError.forbidden("LEV-015", "HR approval permission is required for this stage."));
        }
        if (app.getStatus() == LeaveApplicationStatus.PendingManager && !isHr && !isApplicantsManager) {
            return Result.failure(DomainError.forbidden("LEV-016", "Only the employee's reporting manager or HR can decide this request."));
        }

        EmployeeProfileView applicant = employees.findProfile(tenantId, app.getEmployeeId()).orElse(null);
        LeavePolicy policy = policies.policyFor(tenantId, app.getLeaveTypeId(),
            applicant != null ? applicant.employmentType() : EmployeeEnums.EmploymentType.FullTime).orElse(null);
        LeaveEnums.LeaveApprovalLevels levels = approvalLevels(tenantId, policy);

        LeaveApproval approval = new LeaveApproval();
        approval.setTenantId(tenantId);
        approval.setLeaveApplicationId(app.getId());
        approval.setApprovalLevel(app.getStatus() == LeaveApplicationStatus.PendingManager ? 1 : 2);
        approval.setApproverUserId(CurrentUser.getUserIdOrNull());
        approval.setDecision(req.approve() ? LeaveEnums.LeaveApprovalDecision.Approved : LeaveEnums.LeaveApprovalDecision.Rejected);
        approval.setComments(req.comments());
        approval.setDecidedAtUtc(clock.now());
        approvalRepository.save(approval);

        EmployeeLeaveBalance balance = balances.find(tenantId, app.getEmployeeId(), app.getLeaveTypeId(), app.getFromDate().getYear()).orElse(null);
        LeaveApplicationStatus previous = app.getStatus();
        if (!req.approve()) {
            app.setStatus(LeaveApplicationStatus.Rejected);
            releaseHold(tenantId, app, balance, "Leave rejected - hold released");
        } else if (previous == LeaveApplicationStatus.PendingManager && levels == LeaveEnums.LeaveApprovalLevels.ManagerThenHr) {
            app.setStatus(LeaveApplicationStatus.PendingHr);
            notifications.notifyPermissionHolders(tenantId, PermissionsCatalog.Leave.APPROVE_HR, NotificationEventType.LeaveSubmitted,
                "Leave approval required (HR stage)",
                (applicant != null ? applicant.fullName() : "An employee") + " has manager approval for leave from "
                    + app.getFromDate() + " to " + app.getToDate() + ".", "LeaveApplication", app.getId().toString());
        } else {
            app.setStatus(LeaveApplicationStatus.Approved);
            if (balance != null) {
                balance.setPending(balance.getPending().subtract(app.getTotalDays()).max(BigDecimal.ZERO));
                balance.setUsed(balance.getUsed().add(app.getTotalDays()));
                balances.record(tenantId, app.getEmployeeId(), app.getLeaveTypeId(), app.getId(),
                    LeaveEnums.LeaveTransactionType.Debit, app.getTotalDays(), balance.getAvailable(), "Leave approved and debited", null);
            }
            events.publishEvent(new LeaveApprovedEvent(tenantId, app.getId(), app.getEmployeeId(), app.getFromDate(), app.getToDate(), app.isHalfDay()));
        }

        if (app.getStatus() != LeaveApplicationStatus.PendingHr) {
            NotificationEventType type = app.getStatus() == LeaveApplicationStatus.Approved
                ? NotificationEventType.LeaveApproved : NotificationEventType.LeaveRejected;
            notifications.notifyEmployee(tenantId, app.getEmployeeId(), type, "Leave request " + app.getStatus(),
                "Your leave request from " + app.getFromDate() + " to " + app.getToDate() + " is now " + app.getStatus()
                    + (req.comments() != null && !req.comments().isBlank() ? ". Comment: " + req.comments().trim() : "."),
                "LeaveApplication", app.getId().toString());
        }
        auditService.record(tenantId, "LeaveApplication", app.getId(), req.approve() ? "Approve" : "Reject", previous, app.getStatus());
        return Result.success(toDtos(tenantId, List.of(app)).getFirst());
    }

    @Transactional
    public Result<LeaveApplicationDto> cancelLeave(UUID applicationId) {
        UUID tenantId = TenantContext.requireTenantId();
        LeaveApplication app = applicationRepository.findByIdAndTenantId(applicationId, tenantId).orElse(null);
        if (app == null) {
            return Result.failure(DomainError.notFound("LEV-017", "Leave application not found."));
        }
        boolean isOwner = app.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull());
        boolean isHr = CurrentUser.hasPermission(PermissionsCatalog.Leave.APPROVE_HR);
        if (!isOwner && !isHr) {
            return Result.failure(DomainError.forbidden("LEV-018", "Not authorized to cancel this leave application."));
        }
        if (app.getStatus() == LeaveApplicationStatus.Cancelled || app.getStatus() == LeaveApplicationStatus.Rejected) {
            return Result.failure(DomainError.validation("LEV-019", "Leave application is already closed."));
        }
        LeaveApplicationStatus previous = app.getStatus();
        if (previous == LeaveApplicationStatus.Approved && !isHr) {
            EmployeeProfileView applicant = employees.findProfile(tenantId, app.getEmployeeId()).orElse(null);
            boolean allowed = policies.policyFor(tenantId, app.getLeaveTypeId(),
                    applicant != null ? applicant.employmentType() : EmployeeEnums.EmploymentType.FullTime)
                .map(LeavePolicy::isAllowCancellationAfterApproval).orElse(true);
            if (!allowed) {
                return Result.failure(DomainError.validation("LEV-020", "Policy prohibits cancellation after approval."));
            }
        }
        app.setStatus(LeaveApplicationStatus.Cancelled);
        EmployeeLeaveBalance balance = balances.find(tenantId, app.getEmployeeId(), app.getLeaveTypeId(), app.getFromDate().getYear()).orElse(null);
        if (previous == LeaveApplicationStatus.Approved) {
            if (balance != null) {
                balance.setUsed(balance.getUsed().subtract(app.getTotalDays()).max(BigDecimal.ZERO));
                balances.record(tenantId, app.getEmployeeId(), app.getLeaveTypeId(), app.getId(), LeaveEnums.LeaveTransactionType.Reversal,
                    app.getTotalDays(), balance.getAvailable(), "Approved leave cancelled - balance reversed", null);
            }
            events.publishEvent(new LeaveCancelledEvent(tenantId, app.getId(), app.getEmployeeId(), app.getFromDate(), app.getToDate()));
        } else {
            releaseHold(tenantId, app, balance, "Pending leave cancelled - hold released");
        }
        if (!isOwner) {
            notifications.notifyEmployee(tenantId, app.getEmployeeId(), NotificationEventType.LeaveCancelled, "Leave request cancelled",
                "Your leave request from " + app.getFromDate() + " to " + app.getToDate() + " was cancelled by HR.",
                "LeaveApplication", app.getId().toString());
        }
        auditService.record(tenantId, "LeaveApplication", app.getId(), "Cancel", previous, app.getStatus());
        return Result.success(toDtos(tenantId, List.of(app)).getFirst());
    }

    private void releaseHold(UUID tenantId, LeaveApplication app, EmployeeLeaveBalance balance, String note) {
        if (balance == null) {
            return;
        }
        balance.setPending(balance.getPending().subtract(app.getTotalDays()).max(BigDecimal.ZERO));
        balances.record(tenantId, app.getEmployeeId(), app.getLeaveTypeId(), app.getId(), LeaveEnums.LeaveTransactionType.ReleaseHold,
            app.getTotalDays(), balance.getAvailable(), note, null);
    }

    List<LeaveApplicationDto> toDtos(UUID tenantId, List<LeaveApplication> apps) {
        if (apps.isEmpty()) {
            return List.of();
        }
        Map<UUID, EmployeeSummary> people = EmployeeDirectoryIndex.byId(
            employees.findAll(tenantId, apps.stream().map(LeaveApplication::getEmployeeId).distinct().toList()));
        Map<UUID, String> departments = organization.departmentNames(tenantId);
        Map<UUID, LeaveType> types = policies.typesById(tenantId);
        return apps.stream().map(a -> {
            EmployeeSummary e = people.get(a.getEmployeeId());
            LeaveType t = types.get(a.getLeaveTypeId());
            return new LeaveApplicationDto(a.getId(), a.getEmployeeId(),
                e != null ? e.employeeCode() : "", e != null ? e.fullName() : "",
                e != null ? departments.getOrDefault(e.departmentId(), "") : "",
                a.getLeaveTypeId(), t != null ? t.getCode() : "", t != null ? t.getName() : "",
                a.getFromDate(), a.getToDate(), a.getTotalDays(), a.isHalfDay(), a.getReason(),
                a.getSupportingDocumentName(), a.getStatus(), a.getAppliedAtUtc());
        }).toList();
    }

    /** Small helper to index summaries by id. */
    static final class EmployeeDirectoryIndex {
        static Map<UUID, EmployeeSummary> byId(List<EmployeeSummary> list) {
            return list.stream().collect(java.util.stream.Collectors.toMap(EmployeeSummary::id, s -> s, (a, b) -> a));
        }
    }
}
