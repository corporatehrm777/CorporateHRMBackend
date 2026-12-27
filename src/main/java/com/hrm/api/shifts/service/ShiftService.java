package com.hrm.api.shifts.service;

import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shifts.domain.Shift;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.domain.ShiftPolicy;
import com.hrm.api.shifts.domain.WeeklyOffConfiguration;
import com.hrm.api.shifts.dto.ShiftDtos.EffectiveEmployeeShiftDto;
import com.hrm.api.shifts.dto.ShiftDtos.ResolvedShiftResult;
import com.hrm.api.shifts.dto.ShiftDtos.SaveShiftPolicyRequest;
import com.hrm.api.shifts.dto.ShiftDtos.SaveShiftRequest;
import com.hrm.api.shifts.dto.ShiftDtos.SaveWeeklyOffRequest;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftAssignmentHistoryDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftPolicyDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftSubject;
import com.hrm.api.shifts.dto.ShiftDtos.WeeklyOffConfigDto;
import com.hrm.api.shifts.event.ShiftScheduleChangedEvent;
import com.hrm.api.shifts.repository.BranchShiftAssignmentRepository;
import com.hrm.api.shifts.repository.CompanyDefaultShiftRepository;
import com.hrm.api.shifts.repository.DepartmentShiftAssignmentRepository;
import com.hrm.api.shifts.repository.EmployeeShiftAssignmentRepository;
import com.hrm.api.shifts.repository.ShiftAssignmentHistoryRepository;
import com.hrm.api.shifts.repository.ShiftPolicyRepository;
import com.hrm.api.shifts.repository.ShiftRepository;
import com.hrm.api.shifts.repository.WeeklyOffConfigurationRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Shift templates (SHF-001..007, 013), attendance policies, weekly offs and effective-shift lookup. */
@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final ShiftPolicyRepository policyRepository;
    private final CompanyDefaultShiftRepository companyShiftRepository;
    private final BranchShiftAssignmentRepository branchShiftRepository;
    private final DepartmentShiftAssignmentRepository deptShiftRepository;
    private final EmployeeShiftAssignmentRepository empShiftRepository;
    private final WeeklyOffConfigurationRepository weeklyOffRepository;
    private final ShiftAssignmentHistoryRepository historyRepository;
    private final ShiftResolutionService resolutionService;
    private final EmployeeDirectory employees;
    private final AuditService auditService;
    private final ApplicationEventPublisher events;
    private final TenantClock clock;
    private final int historyListLimit;

    public ShiftService(
        ShiftRepository shiftRepository,
        ShiftPolicyRepository policyRepository,
        CompanyDefaultShiftRepository companyShiftRepository,
        BranchShiftAssignmentRepository branchShiftRepository,
        DepartmentShiftAssignmentRepository deptShiftRepository,
        EmployeeShiftAssignmentRepository empShiftRepository,
        WeeklyOffConfigurationRepository weeklyOffRepository,
        ShiftAssignmentHistoryRepository historyRepository,
        ShiftResolutionService resolutionService,
        EmployeeDirectory employees,
        AuditService auditService,
        ApplicationEventPublisher events,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.shiftRepository = shiftRepository;
        this.policyRepository = policyRepository;
        this.companyShiftRepository = companyShiftRepository;
        this.branchShiftRepository = branchShiftRepository;
        this.deptShiftRepository = deptShiftRepository;
        this.empShiftRepository = empShiftRepository;
        this.weeklyOffRepository = weeklyOffRepository;
        this.historyRepository = historyRepository;
        this.resolutionService = resolutionService;
        this.employees = employees;
        this.auditService = auditService;
        this.events = events;
        this.clock = clock;
        this.historyListLimit = properties.limits().historyListLimit();
    }

    // ---- Shifts ------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ShiftDto> getShifts() {
        UUID tenantId = TenantContext.requireTenantId();
        return shiftRepository.findAllByTenantIdOrderByStartTimeAsc(tenantId).stream().map(ShiftService::toShiftDto).toList();
    }

    @Transactional
    public Result<ShiftDto> createShift(SaveShiftRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = normalizeCode(req.code());
        if (shiftRepository.existsByTenantIdAndCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("SHF-001", "Shift code '" + code + "' already exists."));
        }
        Result<Void> valid = validateThresholds(req.minHoursFullDay(), req.minHoursHalfDay(), req.minHoursAbsentThreshold());
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        Shift s = new Shift();
        s.setTenantId(tenantId);
        applyShift(s, req, code);
        shiftRepository.save(s);
        auditService.record(tenantId, "Shift", s.getId(), "Create", null, toShiftDto(s));
        return Result.success(toShiftDto(s));
    }

    @Transactional
    public Result<ShiftDto> updateShift(UUID id, SaveShiftRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Shift s = shiftRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (s == null) {
            return Result.failure(DomainError.notFound("SHF-002", "Shift not found."));
        }
        String code = normalizeCode(req.code());
        if (!code.equals(s.getCode()) && shiftRepository.existsByTenantIdAndCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("SHF-001", "Shift code '" + code + "' already exists."));
        }
        Result<Void> valid = validateThresholds(req.minHoursFullDay(), req.minHoursHalfDay(), req.minHoursAbsentThreshold());
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        if (s.isActive() && !req.isActive() && isShiftInUse(tenantId, id)) {
            return Result.failure(DomainError.conflict("SHF-019",
                "Shift is used by active assignments; end those assignments before deactivating it (SHF-003)."));
        }
        ShiftDto before = toShiftDto(s);
        applyShift(s, req, code);
        shiftRepository.save(s);
        ShiftDto after = toShiftDto(s);
        auditService.record(tenantId, "Shift", s.getId(), "Update", before, after);
        // Open (non-finalized) attendance is recalculated with the new timings; finalized history is kept (BR-015).
        events.publishEvent(new ShiftScheduleChangedEvent(tenantId, ShiftEnums.ShiftAssignmentLevel.Company, null, null, null));
        return Result.success(after);
    }

    boolean isShiftInUse(UUID tenantId, UUID shiftId) {
        return Stream.of(companyShiftRepository, branchShiftRepository, deptShiftRepository, empShiftRepository)
            .anyMatch(r -> r.existsByTenantIdAndShiftIdAndIsActiveTrue(tenantId, shiftId));
    }

    // ---- Attendance policies -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ShiftPolicyDto> getPolicies() {
        UUID tenantId = TenantContext.requireTenantId();
        return policyRepository.findAllByTenantIdOrderByIsDefaultDescNameAsc(tenantId).stream().map(ShiftService::toPolicyDto).toList();
    }

    @Transactional
    public Result<ShiftPolicyDto> createPolicy(SaveShiftPolicyRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<Void> valid = validatePolicy(tenantId, null, req);
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        boolean firstPolicy = policyRepository.findFirstByTenantIdAndIsDefaultTrue(tenantId).isEmpty();
        ShiftPolicy p = new ShiftPolicy();
        p.setTenantId(tenantId);
        applyPolicy(p, req);
        p.setDefault(req.isDefault() || firstPolicy);
        if (p.isDefault()) {
            clearOtherDefaults(tenantId, p.getId());
        }
        policyRepository.save(p);
        auditService.record(tenantId, "ShiftPolicy", p.getId(), "Create", null, toPolicyDto(p));
        return Result.success(toPolicyDto(p));
    }

    @Transactional
    public Result<ShiftPolicyDto> updatePolicy(UUID id, SaveShiftPolicyRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        ShiftPolicy p = policyRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (p == null) {
            return Result.failure(DomainError.notFound("SHF-017", "Shift policy not found."));
        }
        Result<Void> valid = validatePolicy(tenantId, id, req);
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        if (p.isDefault() && !req.isDefault()) {
            return Result.failure(DomainError.validation("SHF-020",
                "A default attendance policy is required; mark another policy as default instead."));
        }
        ShiftPolicyDto before = toPolicyDto(p);
        applyPolicy(p, req);
        p.setDefault(req.isDefault());
        if (p.isDefault()) {
            clearOtherDefaults(tenantId, p.getId());
        }
        policyRepository.save(p);
        ShiftPolicyDto after = toPolicyDto(p);
        auditService.record(tenantId, "ShiftPolicy", id, "Update", before, after);
        events.publishEvent(new ShiftScheduleChangedEvent(tenantId, ShiftEnums.ShiftAssignmentLevel.Company, null, null, null));
        return Result.success(after);
    }

    private Result<Void> validatePolicy(UUID tenantId, UUID selfId, SaveShiftPolicyRequest req) {
        String name = req.name().trim();
        boolean duplicate = policyRepository.findAllByTenantIdOrderByIsDefaultDescNameAsc(tenantId).stream()
            .anyMatch(other -> other.getName().equalsIgnoreCase(name) && !other.getId().equals(selfId));
        if (duplicate) {
            return Result.failure(DomainError.conflict("SHF-022", "An attendance policy named '" + name + "' already exists."));
        }
        return validateThresholds(req.fullDayMinHours(), req.halfDayMinHours(), req.absentBelowHours());
    }

    /** Full-day >= half-day >= absent thresholds, checked for whichever values are given. */
    private static Result<Void> validateThresholds(BigDecimal fullDay, BigDecimal halfDay, BigDecimal absentBelow) {
        if (fullDay != null && halfDay != null && halfDay.compareTo(fullDay) > 0) {
            return Result.failure(DomainError.validation("SHF-021", "Half-day minimum hours cannot exceed full-day minimum hours."));
        }
        if (halfDay != null && absentBelow != null && absentBelow.compareTo(halfDay) > 0) {
            return Result.failure(DomainError.validation("SHF-021", "Absent threshold cannot exceed half-day minimum hours."));
        }
        return Result.ok();
    }

    private void clearOtherDefaults(UUID tenantId, UUID keepId) {
        policyRepository.findAllByTenantIdOrderByIsDefaultDescNameAsc(tenantId).stream()
            .filter(other -> other.isDefault() && !other.getId().equals(keepId))
            .forEach(other -> other.setDefault(false));
    }

    // ---- Effective shift, history ------------------------------------------------------------

    @Transactional(readOnly = true)
    public Result<EffectiveEmployeeShiftDto> getEffectiveShift(UUID employeeId, LocalDate date) {
        UUID tenantId = TenantContext.requireTenantId();
        EmployeeSummary emp = employees.find(tenantId, employeeId).orElse(null);
        if (emp == null) {
            return Result.failure(DomainError.notFound("SHF-008", "Employee not found."));
        }
        if (!canViewSchedule(tenantId, employeeId)) {
            return Result.failure(DomainError.forbidden("SHF-030", "You can only view your own or your team's shift."));
        }
        LocalDate day = date != null ? date : clock.today(tenantId);
        ResolvedShiftResult resolved = resolutionService.resolve(tenantId,
            new ShiftSubject(emp.id(), emp.departmentId(), emp.branchId()), day);
        boolean off = ShiftResolutionService.isWeeklyOffDate(resolved.weeklyOff(), day);
        return Result.success(new EffectiveEmployeeShiftDto(
            emp.id(), emp.employeeCode(), emp.fullName(), day,
            resolved.hasConfigurationException(), resolved.resolvedFromLevel(),
            resolved.shift() != null ? toShiftDto(resolved.shift()) : null, off, resolved.restDay()));
    }

    private boolean canViewSchedule(UUID tenantId, UUID employeeId) {
        UUID self = CurrentUser.getEmployeeIdOrNull();
        if (employeeId.equals(self) || CurrentUser.hasPermission(PermissionsCatalog.Employees.READ_ALL)
            || CurrentUser.hasPermission(PermissionsCatalog.Shifts.ASSIGN)) {
            return true;
        }
        return self != null && CurrentUser.hasPermission(PermissionsCatalog.Employees.READ_TEAM)
            && employees.isDirectReport(tenantId, self, employeeId);
    }

    @Transactional(readOnly = true)
    public List<ShiftAssignmentHistoryDto> getHistory() {
        UUID tenantId = TenantContext.requireTenantId();
        return historyRepository.findByTenantIdOrderByCreatedAtUtcDesc(
            tenantId, PageRequest.of(0, historyListLimit)).stream()
            .map(h -> new ShiftAssignmentHistoryDto(
                h.getId(), h.getAssignmentLevel(), h.getTargetEntityId(), h.getEmployeeId(),
                h.getShiftId(), h.getRotationId(), h.getEffectiveFrom(), h.getEffectiveTo(), h.getAction(), h.getCreatedAtUtc()))
            .toList();
    }

    // ---- Weekly offs -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<WeeklyOffConfigDto> getWeeklyOffs() {
        UUID tenantId = TenantContext.requireTenantId();
        return weeklyOffRepository.findAllByTenantId(tenantId).stream().map(ShiftService::toWeeklyOffDto).toList();
    }

    @Transactional
    public Result<WeeklyOffConfigDto> saveWeeklyOff(SaveWeeklyOffRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        boolean company = req.scopeLevel() == ShiftEnums.ShiftAssignmentLevel.Company;
        if (company != (req.scopeEntityId() == null)) {
            return Result.failure(DomainError.validation("SHF-023",
                "Company weekly offs have no target; branch, department and employee weekly offs need one."));
        }
        WeeklyOffConfiguration w = weeklyOffRepository
            .findByTenantIdAndScopeLevelAndScopeEntityId(tenantId, req.scopeLevel(), req.scopeEntityId())
            .orElseGet(() -> {
                WeeklyOffConfiguration fresh = new WeeklyOffConfiguration();
                fresh.setTenantId(tenantId);
                fresh.setScopeLevel(req.scopeLevel());
                fresh.setScopeEntityId(req.scopeEntityId());
                return fresh;
            });
        WeeklyOffConfigDto before = w.getRowVersion() == null ? null : toWeeklyOffDto(w);
        w.setSundayOff(req.sundayOff());
        w.setMondayOff(req.mondayOff());
        w.setTuesdayOff(req.tuesdayOff());
        w.setWednesdayOff(req.wednesdayOff());
        w.setThursdayOff(req.thursdayOff());
        w.setFridayOff(req.fridayOff());
        w.setSaturdayOff(req.saturdayOff());
        w.setAlternateSaturdayPattern(req.alternateSaturdayPattern());
        weeklyOffRepository.save(w);
        WeeklyOffConfigDto after = toWeeklyOffDto(w);
        auditService.record(tenantId, "WeeklyOffConfiguration", w.getId(), before == null ? "Create" : "Update", before, after);
        events.publishEvent(new ShiftScheduleChangedEvent(tenantId, req.scopeLevel(), req.scopeEntityId(), null, null));
        return Result.success(after);
    }

    // ---- Mapping -----------------------------------------------------------------------------

    static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static void applyShift(Shift s, SaveShiftRequest req, String code) {
        s.setCode(code);
        s.setName(req.name().trim());
        s.setStartTime(req.startTime());
        s.setEndTime(req.endTime());
        s.setGracePeriodMinutes(req.gracePeriodMinutes());
        s.setBreakDurationMinutes(req.breakDurationMinutes());
        s.setExpectedWorkingHours(req.expectedWorkingHours());
        s.setMinHoursFullDay(req.minHoursFullDay());
        s.setMinHoursHalfDay(req.minHoursHalfDay());
        s.setMinHoursAbsentThreshold(req.minHoursAbsentThreshold());
        // A shift that ends at or before its start time crosses midnight (SHF-013).
        s.setOvernight(req.isOvernight() || !req.endTime().isAfter(req.startTime()));
        s.setActive(req.isActive());
    }

    private static void applyPolicy(ShiftPolicy p, SaveShiftPolicyRequest req) {
        p.setName(req.name().trim());
        p.setFullDayMinHours(req.fullDayMinHours());
        p.setHalfDayMinHours(req.halfDayMinHours());
        p.setAbsentBelowHours(req.absentBelowHours());
        p.setGracePeriodMinutes(req.gracePeriodMinutes());
        p.setMonthlyLateLimit(req.monthlyLateLimit());
        p.setEarlyPunchWindowMinutes(req.earlyPunchWindowMinutes());
        p.setMaxShiftSpanHours(req.maxShiftSpanHours());
        p.setEarlyDepartureGraceMinutes(req.earlyDepartureGraceMinutes());
        p.setLateHalfDayAfterMinutes(req.lateHalfDayAfterMinutes());
        p.setEarlyDepartureHalfDayAfterMinutes(req.earlyDepartureHalfDayAfterMinutes());
        p.setShortDayStatus(req.shortDayStatus());
        p.setDeductConfiguredBreakIfNoBreakPunch(req.deductConfiguredBreakIfNoBreakPunch());
        p.setAllowMultipleBreaks(req.allowMultipleBreaks());
        p.setPunchesOverrideNonWorkingDay(req.punchesOverrideNonWorkingDay());
        p.setOvertimeThresholdHours(req.overtimeThresholdHours());
    }

    public static ShiftDto toShiftDto(Shift s) {
        return new ShiftDto(
            s.getId(), s.getCode(), s.getName(), s.getStartTime(), s.getEndTime(),
            s.getGracePeriodMinutes(), s.getBreakDurationMinutes(),
            s.getExpectedWorkingHours(), s.getMinHoursFullDay(), s.getMinHoursHalfDay(),
            s.getMinHoursAbsentThreshold(), s.isOvernight(), s.isActive());
    }

    static ShiftPolicyDto toPolicyDto(ShiftPolicy p) {
        return new ShiftPolicyDto(
            p.getId(), p.getName(), p.isDefault(), p.getFullDayMinHours(), p.getHalfDayMinHours(), p.getAbsentBelowHours(),
            p.getGracePeriodMinutes(), p.getMonthlyLateLimit(), p.getEarlyPunchWindowMinutes(), p.getMaxShiftSpanHours(),
            p.getEarlyDepartureGraceMinutes(), p.getLateHalfDayAfterMinutes(), p.getEarlyDepartureHalfDayAfterMinutes(),
            p.getShortDayStatus(), p.isDeductConfiguredBreakIfNoBreakPunch(), p.isAllowMultipleBreaks(),
            p.isPunchesOverrideNonWorkingDay(), p.getOvertimeThresholdHours());
    }

    private static WeeklyOffConfigDto toWeeklyOffDto(WeeklyOffConfiguration w) {
        return new WeeklyOffConfigDto(
            w.getId(), w.getScopeLevel(), w.getScopeEntityId(),
            w.isSundayOff(), w.isMondayOff(), w.isTuesdayOff(), w.isWednesdayOff(),
            w.isThursdayOff(), w.isFridayOff(), w.isSaturdayOff(), w.getAlternateSaturdayPattern());
    }

}
