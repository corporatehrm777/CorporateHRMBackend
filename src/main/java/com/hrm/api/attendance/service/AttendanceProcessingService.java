package com.hrm.api.attendance.service;

import com.hrm.api.attendance.domain.AttendanceDetail;
import com.hrm.api.attendance.domain.AttendanceRecord;
import com.hrm.api.attendance.domain.LateArrivalEscalation;
import com.hrm.api.attendance.domain.RawPunchLog;
import com.hrm.api.attendance.dto.AttendanceDtos.FinalizeAttendanceRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.FinalizeAttendanceResultDto;
import com.hrm.api.attendance.dto.AttendanceDtos.ProcessAttendanceRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.ProcessAttendanceResultDto;
import com.hrm.api.attendance.repository.AttendanceDetailRepository;
import com.hrm.api.attendance.repository.AttendanceRecordRepository;
import com.hrm.api.attendance.repository.LateArrivalEscalationRepository;
import com.hrm.api.attendance.repository.RawPunchLogRepository;
import com.hrm.api.attendance.service.AttendanceCalculationEngine.DayContext;
import com.hrm.api.attendance.service.AttendanceCalculationEngine.LeaveCoverage;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.holidays.service.HolidayService;
import com.hrm.api.leave.dto.LeaveDtos.LeaveDay;
import com.hrm.api.leave.service.LeaveQueryService;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shifts.domain.EffectiveShiftRules;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.dto.ShiftDtos.ResolvedShiftResult;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftSubject;
import com.hrm.api.shifts.service.ShiftResolutionService;
import com.hrm.api.tenants.domain.TenantEnums.LateEscalation;
import com.hrm.api.tenants.dto.TenantDtos.CompanySettingDto;
import com.hrm.api.tenants.service.TenantQueryService;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Batch attendance calculation (SRS 22). All inputs (employees, punches, existing records, shift
 * configuration, holidays per branch, approved leave) are loaded in bulk per chunk of employees,
 * so the cost is a handful of queries per chunk instead of ~10 per employee-day. Finalized records
 * are only recalculated when an authorized user explicitly asks for it (BR-015).
 */
@Service
public class AttendanceProcessingService {

    private final AttendanceRecordRepository recordRepository;
    private final AttendanceDetailRepository detailRepository;
    private final RawPunchLogRepository rawPunchRepository;
    private final LateArrivalEscalationRepository escalationRepository;
    private final AttendanceCalculationEngine engine;
    private final ShiftResolutionService shiftResolution;
    private final HolidayService holidays;
    private final LeaveQueryService leave;
    private final EmployeeDirectory employees;
    private final TenantQueryService tenants;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final TenantClock clock;
    private final HrmProperties.Limits limits;
    private final AttendanceBatcher batcher;

    public AttendanceProcessingService(
        AttendanceRecordRepository recordRepository,
        AttendanceDetailRepository detailRepository,
        RawPunchLogRepository rawPunchRepository,
        LateArrivalEscalationRepository escalationRepository,
        AttendanceCalculationEngine engine,
        ShiftResolutionService shiftResolution,
        HolidayService holidays,
        LeaveQueryService leave,
        EmployeeDirectory employees,
        TenantQueryService tenants,
        NotificationService notifications,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties,
        AttendanceBatcher batcher
    ) {
        this.recordRepository = recordRepository;
        this.detailRepository = detailRepository;
        this.rawPunchRepository = rawPunchRepository;
        this.escalationRepository = escalationRepository;
        this.engine = engine;
        this.shiftResolution = shiftResolution;
        this.holidays = holidays;
        this.leave = leave;
        this.employees = employees;
        this.tenants = tenants;
        this.notifications = notifications;
        this.auditService = auditService;
        this.clock = clock;
        this.limits = properties.limits();
        this.batcher = batcher;
    }

    @Transactional
    public Result<ProcessAttendanceResultDto> processAttendance(ProcessAttendanceRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (req.forceRecalculateFinalized() && !CurrentUser.hasPermission(PermissionsCatalog.Attendance.RECALCULATE)) {
            return Result.failure(DomainError.forbidden("ATT-002", "Permission 'attendance.recalculate' required to overwrite finalized records."));
        }
        LocalDate from = req.fromDate() != null ? req.fromDate() : clock.today(tenantId);
        LocalDate to = req.toDate() != null ? req.toDate() : from;
        Result<Void> range = checkRange(from, to);
        if (range.isFailure()) {
            return range.propagateFailure();
        }
        ProcessAttendanceResultDto result = process(tenantId, from, to, req.employeeId(), req.forceRecalculateFinalized());
        if (req.forceRecalculateFinalized()) {
            auditService.record(tenantId, "AttendanceRecord", tenantId, "RecalculateFinalized", null,
                Map.of("from", from, "to", to, "employeeId", String.valueOf(req.employeeId()), "result", result));
        }
        return Result.success(result);
    }

    /** Locks the period's open records (BR-015); later changes need explicit recalculation or correction. */
    @Transactional
    public Result<FinalizeAttendanceResultDto> finalizePeriod(FinalizeAttendanceRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<Void> range = checkRange(req.fromDate(), req.toDate());
        if (range.isFailure()) {
            return range.propagateFailure();
        }
        if (!req.toDate().isBefore(clock.today(tenantId))) {
            return Result.failure(DomainError.validation("ATT-016", "Only completed days (before today) can be finalized."));
        }
        List<UUID> ids = employees.listAll(tenantId).stream()
            .filter(e -> req.branchId() == null || req.branchId().equals(e.branchId()))
            .filter(e -> req.departmentId() == null || req.departmentId().equals(e.departmentId()))
            .map(EmployeeSummary::id).toList();
        long openExceptions = 0;
        int finalized = 0;
        for (List<UUID> chunk : batcher.chunks(ids)) {
            openExceptions += recordRepository.countOpenExceptions(tenantId, chunk, req.fromDate(), req.toDate());
        }
        if (openExceptions > 0 && !req.includeRecordsWithExceptions()) {
            return Result.failure(DomainError.conflict("ATT-017",
                openExceptions + " record(s) still have attendance exceptions; resolve them or finalize including exceptions."));
        }
        for (List<UUID> chunk : batcher.chunks(ids)) {
            finalized += recordRepository.finalize(tenantId, chunk, req.fromDate(), req.toDate(), clock.now());
        }
        FinalizeAttendanceResultDto result = new FinalizeAttendanceResultDto(finalized, openExceptions);
        auditService.record(tenantId, "AttendanceRecord", tenantId, "FinalizePeriod", null, Map.of("request", req, "result", result));
        return Result.success(result);
    }

    private Result<Void> checkRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= limits.maxProcessingDays()) {
            return Result.failure(DomainError.validation("ATT-012",
                "Date range must be ascending and at most " + limits.maxProcessingDays() + " days."));
        }
        return Result.ok();
    }

    /** Recalculates [from, to] for one employee or the whole tenant. */
    @Transactional
    public ProcessAttendanceResultDto process(UUID tenantId, LocalDate from, LocalDate to, UUID employeeId, boolean force) {
        List<EmployeeSummary> scope = (employeeId != null
                ? employees.find(tenantId, employeeId).map(List::of).orElse(List.<EmployeeSummary>of())
                : employees.listAll(tenantId))
            .stream().filter(EmployeeSummary::attendanceProcessingEnabled).toList();
        return processEmployees(tenantId, from, to, scope, force);
    }

    /** Recalculates the given employees; used for scoped recalculation after schedule changes. */
    @Transactional
    public ProcessAttendanceResultDto processEmployees(UUID tenantId, LocalDate from, LocalDate to, List<EmployeeSummary> employeesInScope,
                                                       boolean force) {
        List<EmployeeSummary> scope = employeesInScope.stream().filter(EmployeeSummary::attendanceProcessingEnabled).toList();
        if (scope.isEmpty() || to.isBefore(from)) {
            return new ProcessAttendanceResultDto(0, 0, 0, 0);
        }
        ZoneId zone = clock.zone(tenantId);
        LocalDate today = clock.today(tenantId);
        CompanySettingDto company = tenants.settingsFor(tenantId);
        ShiftResolutionService.ResolutionContext shiftContext = shiftResolution.loadContext(tenantId);
        Map<UUID, Map<Integer, Set<LocalDate>>> holidayCache = new HashMap<>();

        int processed = 0;
        int skipped = 0;
        int exceptions = 0;
        for (List<EmployeeSummary> chunk : batcher.chunks(scope)) {
            List<UUID> ids = chunk.stream().map(EmployeeSummary::id).toList();
            Map<UUID, List<AttendanceCalculationEngine.PunchInput>> punches = rawPunchRepository
                .findAllByTenantIdAndEmployeeIdInAndPunchTimestampUtcBetween(tenantId, ids,
                    from.minusDays(1).atStartOfDay(zone).toInstant(), to.plusDays(2).atStartOfDay(zone).toInstant())
                .stream().filter(p -> p.getEmployeeId() != null)
                .collect(Collectors.groupingBy(RawPunchLog::getEmployeeId,
                    Collectors.mapping(p -> new AttendanceCalculationEngine.PunchInput(p.getPunchTimestampUtc(), p.getEventType()), Collectors.toList())));
            Map<String, AttendanceRecord> existing = recordRepository.findAllByTenantIdAndEmployeeIdInAndAttendanceDateBetween(tenantId, ids, from, to)
                .stream().collect(Collectors.toMap(r -> key(r.getEmployeeId(), r.getAttendanceDate()), r -> r));
            Map<UUID, Map<LocalDate, LeaveDay>> leaveDays = leave.approvedLeaveDays(tenantId, ids, from, to);
            Map<UUID, Set<LocalDate>> optionalHolidays = holidays.selectedOptionalHolidayDates(tenantId, ids);

            List<AttendanceRecord> touched = new ArrayList<>();
            List<AttendanceRecord> newlyMissing = new ArrayList<>();
            Map<UUID, List<AttendanceCalculationEngine.IntervalOutput>> intervals = new HashMap<>();
            Map<UUID, Map<YearMonth, Integer>> lateLimits = new HashMap<>();
            for (EmployeeSummary emp : chunk) {
                ShiftSubject subject = new ShiftSubject(emp.id(), emp.departmentId(), emp.branchId());
                List<AttendanceCalculationEngine.PunchInput> empPunches = punches.getOrDefault(emp.id(), List.of());
                Map<LocalDate, LeaveDay> empLeave = leaveDays.getOrDefault(emp.id(), Map.of());
                Set<LocalDate> empOptional = optionalHolidays.getOrDefault(emp.id(), Set.of());
                for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
                    AttendanceRecord record = existing.get(key(emp.id(), date));
                    if (record != null && record.isFinalized() && !force) {
                        skipped++;
                        continue;
                    }
                    final int year = date.getYear();
                    boolean holiday = holidayCache.computeIfAbsent(emp.branchId(), b -> new HashMap<>())
                        .computeIfAbsent(year, y -> holidays.mandatoryHolidayDates(tenantId, emp.branchId(), y)).contains(date)
                        || empOptional.contains(date);
                    ResolvedShiftResult resolved = ShiftResolutionService.resolve(shiftContext, subject, date);
                    boolean weeklyOff = ShiftResolutionService.isWeeklyOffDate(resolved.weeklyOff(), date);
                    EffectiveShiftRules rules = resolved.shift() != null && resolved.policy() != null
                        ? EffectiveShiftRules.of(resolved.shift(), resolved.policy()) : null;
                    var calc = engine.calculate(new DayContext(date, zone, resolved.shift(), rules, weeklyOff, holiday,
                        resolved.restDay(), coverage(empLeave.get(date), weeklyOff || resolved.restDay(), holiday),
                        company.duplicatePunchWindowSeconds()), empPunches);
                    boolean wasMissing = record != null && record.isHasMissingPunch();
                    if (record == null) {
                        record = new AttendanceRecord();
                        record.setTenantId(tenantId);
                        record.setEmployeeId(emp.id());
                        record.setAttendanceDate(date);
                    }
                    apply(record, resolved, calc);
                    touched.add(record);
                    intervals.put(record.getId(), calc.intervals());
                    processed++;
                    if (calc.hasConfigurationException() || calc.hasMissingPunch() || calc.hasInvalidSequence()) {
                        exceptions++;
                    }
                    if (calc.hasMissingPunch() && !wasMissing && date.isBefore(today)) {
                        newlyMissing.add(record);
                    }
                    int limit = rules != null && rules.monthlyLateLimit() != null ? rules.monthlyLateLimit() : company.monthlyLateArrivalLimit();
                    lateLimits.computeIfAbsent(emp.id(), k -> new HashMap<>()).put(YearMonth.from(date), limit);
                }
            }
            recordRepository.saveAll(touched);
            replaceDetails(tenantId, intervals);
            notifyMissingPunches(tenantId, newlyMissing);
            escalateLateArrivals(tenantId, company, chunk, lateLimits);
        }
        return new ProcessAttendanceResultDto(scope.size(), processed, skipped, exceptions);
    }

    /** Leave counts unless it falls on a weekly off or holiday that the policy does not charge (sandwich rule). */
    private static LeaveCoverage coverage(LeaveDay leaveDay, boolean weeklyOff, boolean holiday) {
        if (leaveDay == null) {
            return LeaveCoverage.NONE;
        }
        if ((holiday && !leaveDay.chargesHoliday()) || (weeklyOff && !holiday && !leaveDay.chargesWeeklyOff())) {
            return LeaveCoverage.NONE;
        }
        return leaveDay.halfDay() ? LeaveCoverage.HALF_DAY : LeaveCoverage.FULL_DAY;
    }

    /** SRS 5.8 step 3: notify the employee (channels follow the company's notification settings). */
    private void notifyMissingPunches(UUID tenantId, List<AttendanceRecord> records) {
        for (AttendanceRecord r : records) {
            notifications.notifyEmployee(tenantId, r.getEmployeeId(), NotificationEventType.MissingPunch,
                "Missing punch on " + r.getAttendanceDate(),
                "Your attendance on " + r.getAttendanceDate() + " has a missing or unmatched punch. "
                    + "Submit a regularization request if the record is wrong.",
                "AttendanceRecord", r.getId().toString());
        }
    }

    /** SRS 5.4: once per employee and month, escalate when late arrivals exceed the configured limit. */
    private void escalateLateArrivals(UUID tenantId, CompanySettingDto company, List<EmployeeSummary> chunk,
                                      Map<UUID, Map<YearMonth, Integer>> lateLimits) {
        if (company.lateEscalation() == LateEscalation.None) {
            return;
        }
        Map<UUID, EmployeeSummary> byId = chunk.stream().collect(Collectors.toMap(EmployeeSummary::id, e -> e));
        Set<YearMonth> months = lateLimits.values().stream().flatMap(m -> m.keySet().stream()).collect(Collectors.toSet());
        for (YearMonth month : months) {
            List<UUID> ids = lateLimits.entrySet().stream().filter(e -> e.getValue().containsKey(month)).map(Map.Entry::getKey).toList();
            Map<UUID, Long> counts = IdCount.toMap(recordRepository.countLateArrivals(tenantId, ids, month.atDay(1), month.atEndOfMonth()));
            Set<UUID> alreadyEscalated = escalationRepository.findAllByTenantIdAndYearMonthAndEmployeeIdIn(tenantId, month.toString(), ids)
                .stream().map(LateArrivalEscalation::getEmployeeId).collect(Collectors.toSet());
            for (UUID employeeId : ids) {
                int limit = lateLimits.get(employeeId).get(month);
                long count = counts.getOrDefault(employeeId, 0L);
                if (limit <= 0 || count <= limit || alreadyEscalated.contains(employeeId)) {
                    continue;
                }
                LateArrivalEscalation escalation = new LateArrivalEscalation();
                escalation.setTenantId(tenantId);
                escalation.setEmployeeId(employeeId);
                escalation.setYearMonth(month.toString());
                escalation.setLateCount((int) count);
                escalation.setMonthlyLimit(limit);
                escalation.setEscalatedAtUtc(clock.now());
                escalationRepository.save(escalation);
                EmployeeSummary emp = byId.get(employeeId);
                String message = emp.fullName() + " has " + count + " late arrivals in " + month + " (limit " + limit + ").";
                notifications.notifyEmployee(tenantId, employeeId, NotificationEventType.LateArrivalLimitExceeded,
                    "Monthly late-arrival limit exceeded", message, "Employee", employeeId.toString());
                notifications.notifyEmployee(tenantId, emp.reportingManagerId(), NotificationEventType.LateArrivalLimitExceeded,
                    "Team member exceeded the late-arrival limit", message, "Employee", employeeId.toString());
                if (company.lateEscalation() == LateEscalation.NotifyManagerAndHr) {
                    notifications.notifyPermissionHolders(tenantId, PermissionsCatalog.Attendance.APPROVE_HR_REGULARIZATION,
                        NotificationEventType.LateArrivalLimitExceeded, "Late-arrival limit exceeded", message, "Employee", employeeId.toString());
                }
            }
        }
    }

    /**
     * SHF-018: recalculates open attendance affected by a schedule change, bounded to the last
     * {@code hrm.limits.auto-recalculation-days} days up to today. Finalized records are kept.
     */
    @Transactional
    public ProcessAttendanceResultDto recalculateAfterScheduleChange(UUID tenantId, ShiftEnums.ShiftAssignmentLevel level, UUID targetId,
                                                                     LocalDate changedFrom, LocalDate changedTo) {
        LocalDate today = clock.today(tenantId);
        LocalDate earliest = today.minusDays(limits.autoRecalculationDays());
        LocalDate from = changedFrom == null || changedFrom.isBefore(earliest) ? earliest : changedFrom;
        LocalDate to = changedTo == null || changedTo.isAfter(today) ? today : changedTo;
        if (to.isBefore(from) || limits.autoRecalculationDays() == 0) {
            return new ProcessAttendanceResultDto(0, 0, 0, 0);
        }
        List<EmployeeSummary> scope = employees.listAll(tenantId).stream().filter(e -> switch (level) {
            case Company -> true;
            case Branch -> e.branchId().equals(targetId);
            case Department -> e.departmentId().equals(targetId);
            case Employee -> e.id().equals(targetId);
        }).toList();
        return processEmployees(tenantId, from, to, scope, false);
    }

    private void replaceDetails(UUID tenantId, Map<UUID, List<AttendanceCalculationEngine.IntervalOutput>> intervals) {
        if (intervals.isEmpty()) {
            return;
        }
        for (List<UUID> chunk : batcher.chunks(new ArrayList<>(intervals.keySet()))) {
            detailRepository.deleteAllByRecordIds(chunk);
        }
        List<AttendanceDetail> details = new ArrayList<>();
        intervals.forEach((recordId, list) -> list.forEach(iv -> {
            AttendanceDetail d = new AttendanceDetail();
            d.setTenantId(tenantId);
            d.setAttendanceRecordId(recordId);
            d.setSequenceOrder(iv.sequenceOrder());
            d.setIntervalType(iv.intervalType());
            d.setStartUtc(iv.startUtc());
            d.setEndUtc(iv.endUtc());
            d.setDurationMinutes(iv.durationMinutes());
            d.setNotes(iv.notes());
            details.add(d);
        }));
        detailRepository.saveAll(details);
    }

    private static void apply(AttendanceRecord r, ResolvedShiftResult resolved, AttendanceCalculationEngine.CalculationResult calc) {
        r.setShiftId(resolved.shift() != null ? resolved.shift().getId() : null);
        r.setShiftNameSnapshot(resolved.shift() != null ? resolved.shift().getName() : resolved.restDay() ? "Rest day" : "Unassigned");
        r.setFirstPunchInUtc(calc.firstPunchInUtc());
        r.setLastPunchOutUtc(calc.lastPunchOutUtc());
        r.setGrossMinutes(calc.grossMinutes());
        r.setBreakMinutes(calc.breakMinutes());
        r.setNetWorkingMinutes(calc.netWorkingMinutes());
        r.setLateMinutes(calc.lateMinutes());
        r.setEarlyDepartureMinutes(calc.earlyDepartureMinutes());
        r.setOvertimeMinutes(calc.overtimeMinutes());
        r.setStatus(calc.status());
        r.setLateArrival(calc.isLateArrival());
        r.setEarlyDeparture(calc.isEarlyDeparture());
        r.setHasMissingPunch(calc.hasMissingPunch());
        r.setHasInvalidSequence(calc.hasInvalidSequence());
        r.setHasConfigurationException(calc.hasConfigurationException());
        r.setExceptionNotes(calc.exceptionNotes());
    }

    private static String key(UUID employeeId, LocalDate date) {
        return employeeId + "|" + date;
    }
}
