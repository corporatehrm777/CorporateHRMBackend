package com.hrm.api.payroll.service;

import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.attendance.domain.AttendanceEnums.AttendanceStatus;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.attendance.service.AttendanceQueryService;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.leave.service.LeaveQueryService;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.payroll.domain.EmployeeSalaryDetail;
import com.hrm.api.payroll.domain.PayrollEnums.PayrollRunStatus;
import com.hrm.api.payroll.domain.PayrollRun;
import com.hrm.api.payroll.domain.PayrollSettings;
import com.hrm.api.payroll.domain.Payslip;
import com.hrm.api.payroll.domain.PayslipLine;
import com.hrm.api.payroll.domain.SalaryComponent;
import com.hrm.api.payroll.domain.SalaryStructure;
import com.hrm.api.payroll.dto.PayrollDtos.CreatePayrollRunRequest;
import com.hrm.api.payroll.dto.PayrollDtos.DisbursePayrollRunRequest;
import com.hrm.api.payroll.dto.PayrollDtos.PayrollRunDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayslipDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayslipLineDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayslipSummaryDto;
import com.hrm.api.payroll.repository.EmployeeSalaryDetailRepository;
import com.hrm.api.payroll.repository.PayrollRunRepository;
import com.hrm.api.payroll.repository.PayslipLineRepository;
import com.hrm.api.payroll.repository.PayslipRepository;
import com.hrm.api.payroll.repository.SalaryComponentRepository;
import com.hrm.api.payroll.repository.SalaryStructureRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.domain.StatusFlow;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shared.web.Csv;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftSubject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monthly payroll runs: calculation from salary structures, attendance and unpaid leave; approval
 * (which publishes payslips to employees) and disbursement. Approved runs are immutable.
 */
@Service
public class PayrollRunService {

    private static final StatusFlow<PayrollRunStatus> FLOW = StatusFlow.of(PayrollRunStatus.class)
        .allow(PayrollRunStatus.Draft, PayrollRunStatus.Calculated)
        .allow(PayrollRunStatus.Calculated, PayrollRunStatus.Calculated, PayrollRunStatus.Approved)
        .allow(PayrollRunStatus.Approved, PayrollRunStatus.Disbursed)
        .build();

    private final PayrollRunRepository runRepository;
    private final PayslipRepository payslipRepository;
    private final PayslipLineRepository lineRepository;
    private final EmployeeSalaryDetailRepository salaryRepository;
    private final SalaryStructureRepository structureRepository;
    private final SalaryComponentRepository componentRepository;
    private final PayrollConfigurationService configuration;
    private final EmployeeDirectory employees;
    private final OrganizationDirectory organization;
    private final AttendanceQueryService attendance;
    private final LeaveQueryService leave;
    private final UserAccountService users;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final TenantClock clock;

    public PayrollRunService(
        PayrollRunRepository runRepository,
        PayslipRepository payslipRepository,
        PayslipLineRepository lineRepository,
        EmployeeSalaryDetailRepository salaryRepository,
        SalaryStructureRepository structureRepository,
        SalaryComponentRepository componentRepository,
        PayrollConfigurationService configuration,
        EmployeeDirectory employees,
        OrganizationDirectory organization,
        AttendanceQueryService attendance,
        LeaveQueryService leave,
        UserAccountService users,
        NotificationService notifications,
        AuditService auditService,
        TenantClock clock
    ) {
        this.runRepository = runRepository;
        this.payslipRepository = payslipRepository;
        this.lineRepository = lineRepository;
        this.salaryRepository = salaryRepository;
        this.structureRepository = structureRepository;
        this.componentRepository = componentRepository;
        this.configuration = configuration;
        this.employees = employees;
        this.organization = organization;
        this.attendance = attendance;
        this.leave = leave;
        this.users = users;
        this.notifications = notifications;
        this.auditService = auditService;
        this.clock = clock;
    }

    // ---- Runs --------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<PayrollRunDto> getRuns() {
        UUID tenantId = TenantContext.requireTenantId();
        return toRunDtos(tenantId, runRepository.findAllByTenantIdOrderByYearDescMonthDesc(tenantId));
    }

    @Transactional
    public Result<PayrollRunDto> createRun(CreatePayrollRunRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (runRepository.existsByTenantIdAndYearAndMonth(tenantId, req.year(), req.month())) {
            return Result.failure(DomainError.conflict("PAY-020", "A payroll run already exists for this month."));
        }
        YearMonth period = YearMonth.of(req.year(), req.month());
        PayrollRun run = new PayrollRun();
        run.setTenantId(tenantId);
        run.setYear(req.year());
        run.setMonth(req.month());
        run.setPeriodStart(period.atDay(1));
        run.setPeriodEnd(period.atEndOfMonth());
        run.setNotes(req.notes() == null ? "" : req.notes().trim());
        runRepository.save(run);
        PayrollRunDto dto = toRunDtos(tenantId, List.of(run)).getFirst();
        auditService.record(tenantId, "PayrollRun", run.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<PayrollRunDto> calculate(UUID runId) {
        UUID tenantId = TenantContext.requireTenantId();
        return findRun(tenantId, runId)
            .flatMap(run -> FLOW.check(run.getStatus(), PayrollRunStatus.Calculated, "PAY-021").map(ok -> run))
            .map(run -> {
                clearPayslips(tenantId, run.getId());
                List<Payslip> payslips = generatePayslips(tenantId, run);
                run.setEmployeeCount(payslips.size());
                run.setTotalGross(sum(payslips, Payslip::getGrossAmount));
                run.setTotalDeductions(sum(payslips, Payslip::getDeductionsAmount));
                run.setTotalNet(sum(payslips, Payslip::getNetAmount));
                run.setStatus(PayrollRunStatus.Calculated);
                run.setCalculatedAtUtc(clock.now());
                runRepository.save(run);
                PayrollRunDto dto = toRunDtos(tenantId, List.of(run)).getFirst();
                auditService.record(tenantId, "PayrollRun", run.getId(), "Calculate", null, dto);
                return dto;
            });
    }

    @Transactional
    public Result<PayrollRunDto> approve(UUID runId) {
        UUID tenantId = TenantContext.requireTenantId();
        return findRun(tenantId, runId)
            .flatMap(run -> FLOW.check(run.getStatus(), PayrollRunStatus.Approved, "PAY-022").map(ok -> run))
            .flatMap(run -> Result.unless(run.getEmployeeCount() == 0,
                DomainError.validation("PAY-023", "The run has no payslips; assign salaries and recalculate.")).map(ok -> run))
            .map(run -> {
                run.setStatus(PayrollRunStatus.Approved);
                run.setApprovedByUserId(CurrentUser.getUserIdOrNull());
                run.setApprovedAtUtc(clock.now());
                runRepository.save(run);
                List<UUID> paid = payslipRepository.findAllByTenantIdAndPayrollRunIdOrderByEmployeeNameAsc(tenantId, run.getId())
                    .stream().map(Payslip::getEmployeeId).toList();
                notifications.notifyEmployees(tenantId, paid, NotificationEventType.PayslipPublished,
                    "Payslip available for " + YearMonth.of(run.getYear(), run.getMonth()),
                    "Your payslip for " + YearMonth.of(run.getYear(), run.getMonth()) + " has been published.",
                    "PayrollRun", run.getId().toString());
                PayrollRunDto dto = toRunDtos(tenantId, List.of(run)).getFirst();
                auditService.record(tenantId, "PayrollRun", run.getId(), "Approve", null, dto);
                return dto;
            });
    }

    @Transactional
    public Result<PayrollRunDto> disburse(UUID runId, DisbursePayrollRunRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findRun(tenantId, runId)
            .flatMap(run -> FLOW.check(run.getStatus(), PayrollRunStatus.Disbursed, "PAY-024").map(ok -> run))
            .map(run -> {
                run.setStatus(PayrollRunStatus.Disbursed);
                run.setDisbursedAtUtc(clock.now());
                run.setPaymentReference(req.paymentReference().trim());
                runRepository.save(run);
                PayrollRunDto dto = toRunDtos(tenantId, List.of(run)).getFirst();
                auditService.record(tenantId, "PayrollRun", run.getId(), "Disburse", null, dto);
                return dto;
            });
    }

    @Transactional
    public Result<Void> deleteRun(UUID runId) {
        UUID tenantId = TenantContext.requireTenantId();
        return findRun(tenantId, runId)
            .flatMap(run -> Result.unless(PayrollConfigurationService.LOCKED.contains(run.getStatus()),
                DomainError.conflict("PAY-025", "Approved payroll runs are permanent records.")).map(ok -> run))
            .map(run -> {
                PayrollRunDto before = toRunDtos(tenantId, List.of(run)).getFirst();
                clearPayslips(tenantId, run.getId());
                runRepository.delete(run);
                auditService.record(tenantId, "PayrollRun", run.getId(), "Delete", before, null);
                return null;
            });
    }

    // ---- Payslips ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Result<List<PayslipSummaryDto>> getRunPayslips(UUID runId) {
        UUID tenantId = TenantContext.requireTenantId();
        return findRun(tenantId, runId).map(run -> payslipRepository.findAllByTenantIdAndPayrollRunIdOrderByEmployeeNameAsc(tenantId, runId)
            .stream().map(p -> toSummary(p, run)).toList());
    }

    /** The caller's published payslips (approved or disbursed runs only). */
    @Transactional(readOnly = true)
    public List<PayslipSummaryDto> getMyPayslips() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        if (employeeId == null) {
            return List.of();
        }
        Map<UUID, PayrollRun> published = runRepository.findAllByTenantIdOrderByYearDescMonthDesc(tenantId).stream()
            .filter(r -> PayrollConfigurationService.LOCKED.contains(r.getStatus()))
            .collect(Collectors.toMap(PayrollRun::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        Map<UUID, Payslip> mine = published.isEmpty() ? Map.of()
            : payslipRepository.findAllByTenantIdAndEmployeeIdAndPayrollRunIdIn(tenantId, employeeId, published.keySet()).stream()
                .collect(Collectors.toMap(Payslip::getPayrollRunId, Function.identity()));
        return published.values().stream().filter(r -> mine.containsKey(r.getId())).map(r -> toSummary(mine.get(r.getId()), r)).toList();
    }

    /** Payroll readers see any payslip; an employee sees their own once it is published. */
    @Transactional(readOnly = true)
    public Result<PayslipDto> getPayslip(UUID payslipId) {
        UUID tenantId = TenantContext.requireTenantId();
        DomainError notFound = DomainError.notFound("PAY-026", "Payslip not found.");
        Payslip payslip = payslipRepository.findByIdAndTenantId(payslipId, tenantId).orElse(null);
        PayrollRun run = payslip == null ? null : runRepository.findByIdAndTenantId(payslip.getPayrollRunId(), tenantId).orElse(null);
        if (payslip == null || run == null) {
            return Result.failure(notFound);
        }
        boolean reader = CurrentUser.hasPermission(PermissionsCatalog.Payroll.READ);
        boolean owner = payslip.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull())
            && PayrollConfigurationService.LOCKED.contains(run.getStatus());
        if (!reader && !owner) {
            return Result.failure(notFound);
        }
        List<PayslipLineDto> lines = lineRepository.findAllByTenantIdAndPayslipIdOrderBySortOrderAsc(tenantId, payslipId).stream()
            .map(l -> new PayslipLineDto(l.getComponentCode(), l.getComponentName(), l.getComponentType(), l.getAmount())).toList();
        return Result.success(new PayslipDto(payslip.getId(), run.getId(), run.getYear(), run.getMonth(), run.getStatus(),
            configuration.currencyCode(tenantId), payslip.getEmployeeId(), payslip.getEmployeeCode(), payslip.getEmployeeName(),
            payslip.getDepartmentName(), payslip.getDesignationName(), payslip.getSalaryStructureName(), payslip.getMonthlyCtc(),
            payslip.getPeriodDays(), payslip.getPayableDays(), payslip.getLopDays(), payslip.getGrossAmount(), payslip.getDeductionsAmount(),
            payslip.getNetAmount(), warnings(payslip), lines));
    }

    /** Bank/finance hand-off file for a run. */
    @Transactional(readOnly = true)
    public Result<String> exportRun(UUID runId) {
        UUID tenantId = TenantContext.requireTenantId();
        String currency = configuration.currencyCode(tenantId);
        return findRun(tenantId, runId).map(run -> Csv.write(
            List.of("Employee Code", "Employee", "Department", "Payable Days", "LOP Days", "Gross", "Deductions", "Net", "Currency"),
            payslipRepository.findAllByTenantIdAndPayrollRunIdOrderByEmployeeNameAsc(tenantId, runId).stream().map(p -> List.of(
                p.getEmployeeCode(), p.getEmployeeName(), p.getDepartmentName(), p.getPayableDays().toPlainString(), p.getLopDays().toPlainString(),
                p.getGrossAmount().toPlainString(), p.getDeductionsAmount().toPlainString(), p.getNetAmount().toPlainString(), currency)).toList()));
    }

    // ---- Calculation -------------------------------------------------------------------------

    private List<Payslip> generatePayslips(UUID tenantId, PayrollRun run) {
        PayrollSettings settings = configuration.settingsFor(tenantId);
        Map<UUID, EmployeeSalaryDetail> salaries = new LinkedHashMap<>();
        salaryRepository.findAllByTenantIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(tenantId, run.getPeriodEnd())
            .forEach(s -> salaries.putIfAbsent(s.getEmployeeId(), s));
        Map<UUID, EmployeeProfileView> profiles = employees.profiles(tenantId, null, null).stream()
            .filter(p -> salaries.containsKey(p.id()) && employedDuring(p, run))
            .collect(Collectors.toMap(EmployeeProfileView::id, Function.identity()));
        if (profiles.isEmpty()) {
            return List.of();
        }
        Map<UUID, EmployeeSummary> summaries = employees.findAll(tenantId, profiles.keySet()).stream()
            .collect(Collectors.toMap(EmployeeSummary::id, Function.identity()));
        Map<UUID, SalaryStructure> structures = structureRepository.findAllByTenantIdAndIdIn(tenantId,
                salaries.values().stream().map(EmployeeSalaryDetail::getSalaryStructureId).collect(Collectors.toSet()))
            .stream().collect(Collectors.toMap(SalaryStructure::getId, Function.identity()));
        Map<UUID, List<PayrollCalculator.ComponentRule>> rules = componentRepository
            .findAllByTenantIdAndSalaryStructureIdInOrderBySortOrderAsc(tenantId, structures.keySet()).stream()
            .collect(Collectors.groupingBy(SalaryComponent::getSalaryStructureId, Collectors.mapping(c -> new PayrollCalculator.ComponentRule(
                c.getCode(), c.getName(), c.getComponentType(), c.getCalculation(), c.getCalculationValue(), c.getBaseComponentCode(), c.isProrated()),
                Collectors.toList())));
        Map<UUID, Map<LocalDate, AttendanceStatus>> statuses = new HashMap<>();
        for (AttendanceRecordDto r : attendance.recordsBetween(tenantId, run.getPeriodStart(), run.getPeriodEnd())) {
            if (profiles.containsKey(r.employeeId())) {
                statuses.computeIfAbsent(r.employeeId(), k -> new HashMap<>()).put(r.attendanceDate(), r.status());
            }
        }
        Map<UUID, ShiftSubject> subjects = summaries.values().stream()
            .collect(Collectors.toMap(EmployeeSummary::id, e -> new ShiftSubject(e.id(), e.departmentId(), e.branchId())));
        Map<UUID, Map<LocalDate, BigDecimal>> unpaid = leave.unpaidLeaveDays(tenantId, subjects, run.getPeriodStart(), run.getPeriodEnd());
        Map<UUID, String> departments = organization.departmentNames(tenantId);
        Map<UUID, String> designations = organization.designationTitles(tenantId);
        PayableDaysCalculator.Rules dayRules = new PayableDaysCalculator.Rules(settings.getPayDayBasis(), settings.getFixedDaysPerMonth(),
            settings.getHalfDayLopFraction(), settings.isExceptionDaysPayable(), settings.isUnrecordedDaysPayable());

        List<Payslip> payslips = new ArrayList<>();
        for (EmployeeProfileView profile : profiles.values()) {
            EmployeeSalaryDetail salary = salaries.get(profile.id());
            SalaryStructure structure = structures.get(salary.getSalaryStructureId());
            EmployeeSummary summary = summaries.get(profile.id());
            if (structure == null || summary == null) {
                continue;
            }
            PayableDaysCalculator.Outcome days = PayableDaysCalculator.calculate(new PayableDaysCalculator.Input(
                run.getPeriodStart(), run.getPeriodEnd(),
                profile.joiningDate() != null ? profile.joiningDate() : run.getPeriodStart(), profile.exitDate(),
                summary.attendanceProcessingEnabled(), statuses.getOrDefault(profile.id(), Map.of()),
                unpaid.getOrDefault(profile.id(), Map.of())), dayRules);
            BigDecimal monthlyCtc = PayrollConfigurationService.monthly(salary.getAnnualCtc());
            PayrollCalculator.Outcome pay = PayrollCalculator.calculate(rules.getOrDefault(structure.getId(), List.of()), monthlyCtc, days.prorationFactor());
            List<String> warnings = new ArrayList<>(days.warnings());
            if (pay.net().signum() < 0) {
                warnings.add("Deductions exceed earnings.");
            }
            Payslip p = new Payslip();
            p.setTenantId(tenantId);
            p.setPayrollRunId(run.getId());
            p.setEmployeeId(profile.id());
            p.setEmployeeCode(profile.employeeCode());
            p.setEmployeeName(profile.fullName());
            p.setDepartmentName(departments.getOrDefault(profile.departmentId(), ""));
            p.setDesignationName(designations.getOrDefault(profile.designationId(), ""));
            p.setSalaryStructureName(structure.getName());
            p.setMonthlyCtc(monthlyCtc);
            p.setPeriodDays(days.periodDays());
            p.setPayableDays(days.payableDays());
            p.setLopDays(days.lopDays());
            p.setGrossAmount(pay.gross());
            p.setDeductionsAmount(pay.deductions());
            p.setNetAmount(pay.net());
            p.setWarnings(String.join("\n", warnings));
            payslipRepository.save(p);
            for (PayrollCalculator.Line line : pay.lines()) {
                PayslipLine l = new PayslipLine();
                l.setTenantId(tenantId);
                l.setPayslipId(p.getId());
                l.setComponentCode(line.code());
                l.setComponentName(line.name());
                l.setComponentType(line.type());
                l.setAmount(line.amount());
                l.setSortOrder(line.sortOrder());
                lineRepository.save(l);
            }
            payslips.add(p);
        }
        return payslips;
    }

    private static boolean employedDuring(EmployeeProfileView p, PayrollRun run) {
        boolean started = p.joiningDate() == null || !p.joiningDate().isAfter(run.getPeriodEnd());
        boolean notLeft = p.exitDate() == null || !p.exitDate().isBefore(run.getPeriodStart());
        return started && notLeft;
    }

    private void clearPayslips(UUID tenantId, UUID runId) {
        List<UUID> ids = payslipRepository.findIdsByRun(tenantId, runId);
        if (!ids.isEmpty()) {
            lineRepository.deleteAllForPayslips(tenantId, ids);
            payslipRepository.deleteAllForRun(tenantId, runId);
            payslipRepository.flush();
        }
    }

    // ---- Mapping -----------------------------------------------------------------------------

    private Result<PayrollRun> findRun(UUID tenantId, UUID runId) {
        return Result.of(runRepository.findByIdAndTenantId(runId, tenantId), DomainError.notFound("PAY-027", "Payroll run not found."));
    }

    private List<PayrollRunDto> toRunDtos(UUID tenantId, List<PayrollRun> runs) {
        String currency = configuration.currencyCode(tenantId);
        Map<UUID, String> approvers = users.displayNames(runs.stream().map(PayrollRun::getApprovedByUserId).filter(Objects::nonNull).toList());
        return runs.stream().map(r -> new PayrollRunDto(r.getId(), r.getYear(), r.getMonth(), r.getPeriodStart(), r.getPeriodEnd(), r.getStatus(),
            r.getEmployeeCount(), r.getTotalGross(), r.getTotalDeductions(), r.getTotalNet(), currency, r.getCalculatedAtUtc(),
            r.getApprovedByUserId() == null ? null : approvers.getOrDefault(r.getApprovedByUserId(), ""), r.getApprovedAtUtc(),
            r.getDisbursedAtUtc(), r.getPaymentReference(), r.getNotes())).toList();
    }

    private static PayslipSummaryDto toSummary(Payslip p, PayrollRun run) {
        return new PayslipSummaryDto(p.getId(), run.getId(), run.getYear(), run.getMonth(), p.getEmployeeId(), p.getEmployeeCode(),
            p.getEmployeeName(), p.getDepartmentName(), p.getPayableDays(), p.getLopDays(), p.getGrossAmount(), p.getDeductionsAmount(),
            p.getNetAmount(), !p.getWarnings().isBlank());
    }

    private static List<String> warnings(Payslip p) {
        return p.getWarnings().isBlank() ? List.of() : Arrays.asList(p.getWarnings().split("\n"));
    }

    private static BigDecimal sum(List<Payslip> payslips, Function<Payslip, BigDecimal> amount) {
        return payslips.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
