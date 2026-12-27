package com.hrm.api.holidays.service;

import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.holidays.domain.BranchHolidayMapping;
import com.hrm.api.holidays.domain.EmployeeHolidayAssignment;
import com.hrm.api.holidays.domain.Holiday;
import com.hrm.api.holidays.domain.HolidayCalendar;
import com.hrm.api.holidays.domain.HolidayEnums.HolidayScopeType;
import com.hrm.api.holidays.dto.HolidayDtos.ApplicableHolidayDto;
import com.hrm.api.holidays.dto.HolidayDtos.HolidayCalendarDto;
import com.hrm.api.holidays.dto.HolidayDtos.HolidayDto;
import com.hrm.api.holidays.dto.HolidayDtos.OptionalHolidayAllowanceDto;
import com.hrm.api.holidays.dto.HolidayDtos.SaveHolidayCalendarRequest;
import com.hrm.api.holidays.dto.HolidayDtos.SaveHolidayRequest;
import com.hrm.api.holidays.event.HolidaysChangedEvent;
import com.hrm.api.holidays.repository.BranchHolidayMappingRepository;
import com.hrm.api.holidays.repository.EmployeeHolidayAssignmentRepository;
import com.hrm.api.holidays.repository.HolidayCalendarRepository;
import com.hrm.api.holidays.repository.HolidayRepository;
import com.hrm.api.organization.dto.OrganizationDtos.BranchSummary;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.tenants.service.TenantQueryService;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Company-wide, state-wise and branch-wise holiday calendars (SRS 9, BR-011). An employee's holidays
 * are the company-wide calendars, the calendars of the branch's state and the calendars mapped to
 * the branch; optional holidays count only once the employee selects them.
 */
@Service
public class HolidayService {

    private final HolidayCalendarRepository calendarRepository;
    private final HolidayRepository holidayRepository;
    private final BranchHolidayMappingRepository branchMappingRepository;
    private final EmployeeHolidayAssignmentRepository employeeHolidayRepository;
    private final OrganizationDirectory organization;
    private final EmployeeDirectory employees;
    private final TenantQueryService tenants;
    private final AuditService auditService;
    private final ApplicationEventPublisher events;
    private final TenantClock clock;

    public HolidayService(
        HolidayCalendarRepository calendarRepository,
        HolidayRepository holidayRepository,
        BranchHolidayMappingRepository branchMappingRepository,
        EmployeeHolidayAssignmentRepository employeeHolidayRepository,
        OrganizationDirectory organization,
        EmployeeDirectory employees,
        TenantQueryService tenants,
        AuditService auditService,
        ApplicationEventPublisher events,
        TenantClock clock
    ) {
        this.calendarRepository = calendarRepository;
        this.holidayRepository = holidayRepository;
        this.branchMappingRepository = branchMappingRepository;
        this.employeeHolidayRepository = employeeHolidayRepository;
        this.organization = organization;
        this.employees = employees;
        this.tenants = tenants;
        this.auditService = auditService;
        this.events = events;
        this.clock = clock;
    }

    // ---- Calendars ---------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<HolidayCalendarDto> getCalendars(Integer year) {
        UUID tenantId = TenantContext.requireTenantId();
        List<HolidayCalendar> calendars = year != null
            ? calendarRepository.findByTenantIdAndYearOrderByNameAsc(tenantId, year)
            : calendarRepository.findByTenantIdOrderByYearDescNameAsc(tenantId);
        return toCalendarDtos(tenantId, calendars);
    }

    @Transactional
    public Result<HolidayCalendarDto> createCalendar(SaveHolidayCalendarRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<Set<UUID>> branches = validateCalendar(tenantId, req);
        if (branches.isFailure()) {
            return branches.propagateFailure();
        }
        HolidayCalendar cal = new HolidayCalendar();
        cal.setTenantId(tenantId);
        applyCalendar(cal, req);
        calendarRepository.save(cal);
        saveMappings(tenantId, cal.getId(), branches.getValue());
        HolidayCalendarDto dto = toCalendarDtos(tenantId, List.of(cal)).getFirst();
        auditService.record(tenantId, "HolidayCalendar", cal.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<HolidayCalendarDto> updateCalendar(UUID id, SaveHolidayCalendarRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        HolidayCalendar cal = calendarRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (cal == null) {
            return Result.failure(DomainError.notFound("HOL-003", "Holiday calendar not found."));
        }
        Result<Set<UUID>> branches = validateCalendar(tenantId, req);
        if (branches.isFailure()) {
            return branches.propagateFailure();
        }
        if (req.year() != cal.getYear()
            && holidayRepository.findByTenantIdAndHolidayCalendarIdOrderByHolidayDateAsc(tenantId, id).stream().anyMatch(h -> h.getHolidayDate().getYear() != req.year())) {
            return Result.failure(DomainError.validation("HOL-007", "The calendar still has holidays in " + cal.getYear() + "; move or delete them first."));
        }
        HolidayCalendarDto before = toCalendarDtos(tenantId, List.of(cal)).getFirst();
        applyCalendar(cal, req);
        branchMappingRepository.deleteAllForCalendar(tenantId, id);
        branchMappingRepository.flush();
        saveMappings(tenantId, id, branches.getValue());
        HolidayCalendarDto after = toCalendarDtos(tenantId, List.of(cal)).getFirst();
        auditService.record(tenantId, "HolidayCalendar", id, "Update", before, after);
        publishYear(tenantId, cal.getYear());
        return Result.success(after);
    }

    private Result<Set<UUID>> validateCalendar(UUID tenantId, SaveHolidayCalendarRequest req) {
        if (req.scopeType() == HolidayScopeType.StateWise && req.stateId() == null) {
            return Result.failure(DomainError.validation("HOL-001", "State-wise holiday calendars require a stateId."));
        }
        if (req.stateId() != null && !organization.stateExists(tenantId, req.stateId())) {
            return Result.failure(DomainError.notFound("HOL-002", "Selected state not found."));
        }
        Set<UUID> requested = req.branchIds() == null ? Set.of() : new HashSet<>(req.branchIds());
        if (req.scopeType() == HolidayScopeType.BranchWise && requested.isEmpty()) {
            return Result.failure(DomainError.validation("HOL-008", "Branch-wise holiday calendars need at least one branch."));
        }
        if (!organization.branchNames(tenantId).keySet().containsAll(requested)) {
            return Result.failure(DomainError.notFound("HOL-009", "One or more selected branches were not found."));
        }
        return Result.success(req.scopeType() == HolidayScopeType.BranchWise ? requested : Set.of());
    }

    private static void applyCalendar(HolidayCalendar cal, SaveHolidayCalendarRequest req) {
        cal.setName(req.name().trim());
        cal.setYear(req.year());
        cal.setScopeType(req.scopeType());
        cal.setStateId(req.scopeType() == HolidayScopeType.StateWise ? req.stateId() : null);
        cal.setDefault(req.isDefault());
        cal.setActive(req.isActive());
    }

    private void saveMappings(UUID tenantId, UUID calendarId, Collection<UUID> branchIds) {
        for (UUID branchId : branchIds) {
            BranchHolidayMapping mapping = new BranchHolidayMapping();
            mapping.setTenantId(tenantId);
            mapping.setBranchId(branchId);
            mapping.setHolidayCalendarId(calendarId);
            branchMappingRepository.save(mapping);
        }
    }

    // ---- Holidays ----------------------------------------------------------------------------

    @Transactional
    public Result<HolidayDto> addHoliday(SaveHolidayRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        HolidayCalendar cal = calendarRepository.findByIdAndTenantId(req.holidayCalendarId(), tenantId).orElse(null);
        Result<Void> valid = validateHoliday(tenantId, cal, req, null);
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        Holiday holiday = new Holiday();
        holiday.setTenantId(tenantId);
        applyHoliday(holiday, req);
        holidayRepository.save(holiday);
        HolidayDto dto = toHolidayDto(holiday);
        auditService.record(tenantId, "Holiday", holiday.getId(), "Create", null, dto);
        events.publishEvent(new HolidaysChangedEvent(tenantId, holiday.getHolidayDate(), holiday.getHolidayDate()));
        return Result.success(dto);
    }

    @Transactional
    public Result<HolidayDto> updateHoliday(UUID id, SaveHolidayRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Holiday holiday = holidayRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (holiday == null) {
            return Result.failure(DomainError.notFound("HOL-005", "Holiday not found."));
        }
        HolidayCalendar cal = calendarRepository.findByIdAndTenantId(req.holidayCalendarId(), tenantId).orElse(null);
        Result<Void> valid = validateHoliday(tenantId, cal, req, holiday);
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        HolidayDto before = toHolidayDto(holiday);
        LocalDate previousDate = holiday.getHolidayDate();
        applyHoliday(holiday, req);
        HolidayDto after = toHolidayDto(holiday);
        auditService.record(tenantId, "Holiday", id, "Update", before, after);
        LocalDate from = previousDate.isBefore(holiday.getHolidayDate()) ? previousDate : holiday.getHolidayDate();
        LocalDate to = previousDate.isAfter(holiday.getHolidayDate()) ? previousDate : holiday.getHolidayDate();
        events.publishEvent(new HolidaysChangedEvent(tenantId, from, to));
        return Result.success(after);
    }

    /** Past holidays stay as history (finalized attendance refers to them); only upcoming ones can be removed. */
    @Transactional
    public Result<Void> deleteHoliday(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        Holiday holiday = holidayRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (holiday == null) {
            return Result.failure(DomainError.notFound("HOL-005", "Holiday not found."));
        }
        if (holiday.getHolidayDate().isBefore(clock.today(tenantId))) {
            return Result.failure(DomainError.validation("HOL-010", "Past holidays are kept as history and cannot be deleted."));
        }
        HolidayDto before = toHolidayDto(holiday);
        employeeHolidayRepository.deleteAllForHoliday(tenantId, id);
        holidayRepository.delete(holiday);
        auditService.record(tenantId, "Holiday", id, "Delete", before, null);
        events.publishEvent(new HolidaysChangedEvent(tenantId, before.holidayDate(), before.holidayDate()));
        return Result.ok();
    }

    private Result<Void> validateHoliday(UUID tenantId, HolidayCalendar cal, SaveHolidayRequest req, Holiday self) {
        if (cal == null) {
            return Result.failure(DomainError.notFound("HOL-003", "Holiday calendar not found."));
        }
        if (req.holidayDate().getYear() != cal.getYear()) {
            return Result.failure(DomainError.validation("HOL-011", "The holiday date must fall in the calendar year " + cal.getYear() + "."));
        }
        boolean sameSlot = self != null && self.getHolidayCalendarId().equals(cal.getId()) && self.getHolidayDate().equals(req.holidayDate());
        if (!sameSlot && holidayRepository.existsByTenantIdAndHolidayCalendarIdAndHolidayDate(tenantId, cal.getId(), req.holidayDate())) {
            return Result.failure(DomainError.conflict("HOL-012", "The calendar already has a holiday on " + req.holidayDate() + "."));
        }
        return Result.ok();
    }

    private static void applyHoliday(Holiday holiday, SaveHolidayRequest req) {
        holiday.setHolidayCalendarId(req.holidayCalendarId());
        holiday.setName(req.name().trim());
        holiday.setHolidayDate(req.holidayDate());
        holiday.setOptional(req.isOptional());
        holiday.setDescription(req.description() != null ? req.description().trim() : "");
    }

    // ---- Applicable holidays -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ApplicableHolidayDto> getApplicableHolidaysForCurrentUser(int year) {
        return getApplicableHolidays(TenantContext.requireTenantId(), CurrentUser.getEmployeeIdOrNull(), year);
    }

    @Transactional(readOnly = true)
    public List<ApplicableHolidayDto> getApplicableHolidays(UUID tenantId, UUID employeeId, int year) {
        EmployeeSummary emp = employeeId != null ? employees.find(tenantId, employeeId).orElse(null) : null;
        List<HolidayCalendar> calendars = applicableCalendars(tenantId, emp != null ? emp.branchId() : null, year);
        if (calendars.isEmpty()) {
            return List.of();
        }
        Set<UUID> selected = employeeId == null ? Set.of() : employeeHolidayRepository.findByTenantIdAndEmployeeId(tenantId, employeeId)
            .stream().map(EmployeeHolidayAssignment::getHolidayId).collect(Collectors.toSet());
        Map<UUID, HolidayCalendar> calById = calendars.stream().collect(Collectors.toMap(HolidayCalendar::getId, c -> c));
        return holidayRepository.findByTenantIdAndHolidayCalendarIdInOrderByHolidayDateAsc(tenantId, calById.keySet()).stream()
            .map(h -> {
                HolidayCalendar cal = calById.get(h.getHolidayCalendarId());
                return new ApplicableHolidayDto(h.getId(), h.getName(), h.getHolidayDate(), h.isOptional(),
                    cal.getName(), cal.getScopeType(), selected.contains(h.getId()));
            })
            .sorted(Comparator.comparing(ApplicableHolidayDto::holidayDate).thenComparing(ApplicableHolidayDto::name))
            .toList();
    }

    /** Calendars that apply to a branch: company-wide, the branch's state, and calendars mapped to the branch. */
    private List<HolidayCalendar> applicableCalendars(UUID tenantId, UUID branchId, int year) {
        UUID stateId = branchId == null ? null : organization.findBranch(tenantId, branchId).map(BranchSummary::stateId).orElse(null);
        Set<UUID> branchCalendarIds = branchId == null ? Set.of() : branchMappingRepository.findByTenantIdAndBranchId(tenantId, branchId)
            .stream().map(BranchHolidayMapping::getHolidayCalendarId).collect(Collectors.toSet());
        return calendarRepository.findByTenantIdAndYearAndIsActiveTrue(tenantId, year).stream()
            .filter(c -> c.getScopeType() == HolidayScopeType.CompanyWide
                || (c.getScopeType() == HolidayScopeType.StateWise && stateId != null && stateId.equals(c.getStateId()))
                || (c.getScopeType() == HolidayScopeType.BranchWise && branchCalendarIds.contains(c.getId())))
            .toList();
    }

    /** Mandatory holiday dates for everyone in a branch (attendance calls this once per branch and year). */
    @Transactional(readOnly = true)
    public Set<LocalDate> mandatoryHolidayDates(UUID tenantId, UUID branchId, int year) {
        List<UUID> calendarIds = applicableCalendars(tenantId, branchId, year).stream().map(HolidayCalendar::getId).toList();
        if (calendarIds.isEmpty()) {
            return Set.of();
        }
        return holidayRepository.findByTenantIdAndHolidayCalendarIdInOrderByHolidayDateAsc(tenantId, calendarIds).stream()
            .filter(h -> !h.isOptional()).map(Holiday::getHolidayDate).collect(Collectors.toUnmodifiableSet());
    }

    /** Optional holidays each employee selected, by date (one query for a batch of employees). */
    @Transactional(readOnly = true)
    public Map<UUID, Set<LocalDate>> selectedOptionalHolidayDates(UUID tenantId, Collection<UUID> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        List<EmployeeHolidayAssignment> selections = employeeHolidayRepository.findByTenantIdAndEmployeeIdIn(tenantId, employeeIds);
        if (selections.isEmpty()) {
            return Map.of();
        }
        Map<UUID, LocalDate> dates = holidayRepository.findByTenantIdAndIdIn(tenantId,
                selections.stream().map(EmployeeHolidayAssignment::getHolidayId).distinct().toList())
            .stream().collect(Collectors.toMap(Holiday::getId, Holiday::getHolidayDate));
        Map<UUID, Set<LocalDate>> out = new HashMap<>();
        for (EmployeeHolidayAssignment a : selections) {
            LocalDate d = dates.get(a.getHolidayId());
            if (d != null) {
                out.computeIfAbsent(a.getEmployeeId(), k -> new HashSet<>()).add(d);
            }
        }
        return out;
    }

    // ---- Optional holiday selection (PND-010) ------------------------------------------------

    @Transactional(readOnly = true)
    public Result<OptionalHolidayAllowanceDto> getOptionalAllowance(int year) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        if (employeeId == null) {
            return Result.failure(DomainError.forbidden("HOL-004", "An employee profile is required for optional holidays."));
        }
        int max = tenants.settingsFor(tenantId).maxOptionalHolidaysPerYear();
        long selected = selectedCount(tenantId, employeeId, year);
        return Result.success(new OptionalHolidayAllowanceDto(year, max, selected, Math.max(0, max - selected)));
    }

    @Transactional
    public Result<Void> selectOptionalHoliday(UUID holidayId) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        Result<Holiday> eligible = eligibleOptionalHoliday(tenantId, employeeId, holidayId);
        if (eligible.isFailure()) {
            return eligible.propagateFailure();
        }
        Holiday holiday = eligible.getValue();
        if (employeeHolidayRepository.findByTenantIdAndEmployeeIdAndHolidayId(tenantId, employeeId, holidayId).isPresent()) {
            return Result.ok();
        }
        int max = tenants.settingsFor(tenantId).maxOptionalHolidaysPerYear();
        if (selectedCount(tenantId, employeeId, holiday.getHolidayDate().getYear()) >= max) {
            return Result.failure(DomainError.validation("HOL-013", "You can select at most " + max + " optional holiday(s) per year."));
        }
        EmployeeHolidayAssignment assignment = new EmployeeHolidayAssignment();
        assignment.setTenantId(tenantId);
        assignment.setEmployeeId(employeeId);
        assignment.setHolidayId(holidayId);
        assignment.setSelectedAtUtc(clock.now());
        employeeHolidayRepository.save(assignment);
        auditService.record(tenantId, "EmployeeHolidayAssignment", assignment.getId(), "Select", null, holiday.getName());
        events.publishEvent(new HolidaysChangedEvent(tenantId, holiday.getHolidayDate(), holiday.getHolidayDate()));
        return Result.ok();
    }

    @Transactional
    public Result<Void> deselectOptionalHoliday(UUID holidayId) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        Result<Holiday> eligible = eligibleOptionalHoliday(tenantId, employeeId, holidayId);
        if (eligible.isFailure()) {
            return eligible.propagateFailure();
        }
        employeeHolidayRepository.findByTenantIdAndEmployeeIdAndHolidayId(tenantId, employeeId, holidayId).ifPresent(a -> {
            employeeHolidayRepository.delete(a);
            auditService.record(tenantId, "EmployeeHolidayAssignment", a.getId(), "Deselect", eligible.getValue().getName(), null);
        });
        events.publishEvent(new HolidaysChangedEvent(tenantId, eligible.getValue().getHolidayDate(), eligible.getValue().getHolidayDate()));
        return Result.ok();
    }

    /** An upcoming optional holiday from one of the employee's applicable calendars. */
    private Result<Holiday> eligibleOptionalHoliday(UUID tenantId, UUID employeeId, UUID holidayId) {
        if (employeeId == null) {
            return Result.failure(DomainError.forbidden("HOL-004", "An employee profile is required to select an optional holiday."));
        }
        Holiday holiday = holidayRepository.findByIdAndTenantId(holidayId, tenantId).orElse(null);
        if (holiday == null) {
            return Result.failure(DomainError.notFound("HOL-005", "Holiday not found."));
        }
        if (!holiday.isOptional()) {
            return Result.failure(DomainError.validation("HOL-006", "Only optional holidays can be selected."));
        }
        if (holiday.getHolidayDate().isBefore(clock.today(tenantId))) {
            return Result.failure(DomainError.validation("HOL-014", "Past optional holidays can no longer be changed."));
        }
        UUID branchId = employees.find(tenantId, employeeId).map(EmployeeSummary::branchId).orElse(null);
        boolean applicable = applicableCalendars(tenantId, branchId, holiday.getHolidayDate().getYear()).stream()
            .anyMatch(c -> c.getId().equals(holiday.getHolidayCalendarId()));
        if (!applicable) {
            return Result.failure(DomainError.forbidden("HOL-015", "This holiday is not part of your holiday calendar."));
        }
        return Result.success(holiday);
    }

    private long selectedCount(UUID tenantId, UUID employeeId, int year) {
        List<UUID> optionalIds = employeeHolidayRepository.findByTenantIdAndEmployeeId(tenantId, employeeId).stream()
            .map(EmployeeHolidayAssignment::getHolidayId).toList();
        if (optionalIds.isEmpty()) {
            return 0;
        }
        return holidayRepository.findByTenantIdAndIdIn(tenantId, optionalIds).stream()
            .filter(h -> h.getHolidayDate().getYear() == year).count();
    }

    private void publishYear(UUID tenantId, int year) {
        events.publishEvent(new HolidaysChangedEvent(tenantId, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)));
    }

    // ---- Mapping -----------------------------------------------------------------------------

    private List<HolidayCalendarDto> toCalendarDtos(UUID tenantId, List<HolidayCalendar> calendars) {
        if (calendars.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = calendars.stream().map(HolidayCalendar::getId).toList();
        Map<UUID, List<UUID>> branchIds = branchMappingRepository.findByTenantIdAndHolidayCalendarIdIn(tenantId, ids).stream()
            .collect(Collectors.groupingBy(BranchHolidayMapping::getHolidayCalendarId,
                Collectors.mapping(BranchHolidayMapping::getBranchId, Collectors.toList())));
        Map<UUID, List<HolidayDto>> holidays = holidayRepository.findByTenantIdAndHolidayCalendarIdInOrderByHolidayDateAsc(tenantId, ids).stream()
            .collect(Collectors.groupingBy(Holiday::getHolidayCalendarId, Collectors.mapping(HolidayService::toHolidayDto, Collectors.toList())));
        Map<UUID, String> stateNames = organization.stateNames(tenantId);
        return calendars.stream().map(c -> new HolidayCalendarDto(
            c.getId(), c.getName(), c.getYear(), c.getScopeType(),
            c.getStateId(), c.getStateId() != null ? stateNames.get(c.getStateId()) : null,
            c.isDefault(), c.isActive(), branchIds.getOrDefault(c.getId(), List.of()), holidays.getOrDefault(c.getId(), List.of())))
            .toList();
    }

    private static HolidayDto toHolidayDto(Holiday h) {
        return new HolidayDto(h.getId(), h.getHolidayCalendarId(), h.getName(), h.getHolidayDate(), h.isOptional(), h.getDescription());
    }
}
