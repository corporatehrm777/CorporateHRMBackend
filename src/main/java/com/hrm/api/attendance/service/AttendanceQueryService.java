package com.hrm.api.attendance.service;

import com.hrm.api.attendance.domain.AttendanceDetail;
import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.attendance.domain.AttendanceRecord;
import com.hrm.api.attendance.domain.AttendanceRegularizationRequest;
import com.hrm.api.attendance.domain.RawPunchLog;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceAdjustmentDto;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.attendance.dto.AttendanceDtos.RawPunchLogDto;
import com.hrm.api.attendance.dto.AttendanceDtos.RegularizationRequestDto;
import com.hrm.api.attendance.repository.AttendanceAdjustmentRepository;
import com.hrm.api.attendance.repository.AttendanceDetailRepository;
import com.hrm.api.attendance.repository.AttendanceRecordRepository;
import com.hrm.api.attendance.repository.AttendanceRegularizationRequestRepository;
import com.hrm.api.attendance.repository.RawPunchLogRepository;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.service.EmployeeAccessScope;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shared.web.PagedResult;
import com.hrm.api.shared.web.Paging;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Attendance reads (HTTP use cases) and the module's read API for payroll and analytics. */
@Service
public class AttendanceQueryService {

    private final AttendanceRecordRepository recordRepository;
    private final AttendanceDetailRepository detailRepository;
    private final RawPunchLogRepository rawPunchRepository;
    private final AttendanceRegularizationRequestRepository regularizationRepository;
    private final AttendanceAdjustmentRepository adjustmentRepository;
    private final EmployeeDirectory employees;
    private final EmployeeAccessScope accessScope;
    private final OrganizationDirectory organization;
    private final TenantClock clock;
    private final int defaultRangeDays;
    private final Paging paging;
    private final int rawPunchListLimit;
    private final int workflowListLimit;

    public AttendanceQueryService(
        AttendanceRecordRepository recordRepository,
        AttendanceDetailRepository detailRepository,
        RawPunchLogRepository rawPunchRepository,
        AttendanceRegularizationRequestRepository regularizationRepository,
        AttendanceAdjustmentRepository adjustmentRepository,
        EmployeeDirectory employees,
        EmployeeAccessScope accessScope,
        OrganizationDirectory organization,
        TenantClock clock,
        com.hrm.api.shared.config.HrmProperties properties,
        Paging paging
    ) {
        this.recordRepository = recordRepository;
        this.detailRepository = detailRepository;
        this.rawPunchRepository = rawPunchRepository;
        this.regularizationRepository = regularizationRepository;
        this.adjustmentRepository = adjustmentRepository;
        this.employees = employees;
        this.accessScope = accessScope;
        this.organization = organization;
        this.clock = clock;
        this.defaultRangeDays = properties.limits().defaultQueryRangeDays();
        this.paging = paging;
        this.rawPunchListLimit = properties.limits().rawPunchListLimit();
        this.workflowListLimit = properties.limits().workflowListLimit();
    }

    @Transactional(readOnly = true)
    public PagedResult<AttendanceRecordDto> getRecords(LocalDate fromDate, LocalDate toDate, UUID employeeId, UUID branchId,
                                                       AttendanceEnums.AttendanceStatus status, int page, Integer pageSize) {
        UUID tenantId = TenantContext.requireTenantId();
        LocalDate today = clock.today(tenantId);
        LocalDate to = toDate != null ? toDate : today;
        LocalDate from = fromDate != null ? fromDate : to.minusDays(defaultRangeDays);
        VisibleEmployees visible = accessScope.resolve(tenantId, AttendanceScopes.ALL, AttendanceScopes.TEAM);

        Set<UUID> filter = null; // null = no employee restriction
        if (!visible.all()) {
            filter = new HashSet<>(visible.ids());
        }
        if (employeeId != null) {
            filter = filter == null ? new HashSet<>(Set.of(employeeId)) : intersect(filter, Set.of(employeeId));
        }
        if (branchId != null) {
            Set<UUID> inBranch = employees.listAll(tenantId).stream().filter(e -> branchId.equals(e.branchId()))
                .map(EmployeeSummary::id).collect(Collectors.toSet());
            filter = filter == null ? inBranch : intersect(filter, inBranch);
        }
        boolean all = filter == null;
        Collection<UUID> ids = all || filter.isEmpty() ? List.of(AttendanceScopes.NO_EMPLOYEE) : filter;
        Page<AttendanceRecord> rows = recordRepository.search(tenantId, from, to, all, ids, status,
            paging.of(page, pageSize, Sort.by(Sort.Order.desc("attendanceDate"), Sort.Order.asc("employeeId"))));

        Map<UUID, EmployeeSummary> people = index(employees.findAll(tenantId,
            rows.getContent().stream().map(AttendanceRecord::getEmployeeId).distinct().toList()));
        Map<UUID, List<AttendanceDetail>> details = rows.isEmpty() ? Map.of()
            : detailRepository.findAllByAttendanceRecordIdIn(rows.getContent().stream().map(AttendanceRecord::getId).toList())
                .stream().collect(Collectors.groupingBy(AttendanceDetail::getAttendanceRecordId));
        Map<UUID, String> deptNames = organization.departmentNames(tenantId);
        Map<UUID, String> branchNames = organization.branchNames(tenantId);
        return PagedResult.from(rows, r -> AttendanceMapper.toRecordDto(r, people.get(r.getEmployeeId()), deptNames, branchNames,
            details.getOrDefault(r.getId(), List.of())));
    }

    @Transactional(readOnly = true)
    public List<RawPunchLogDto> getRawPunches(LocalDate fromDate, LocalDate toDate) {
        UUID tenantId = TenantContext.requireTenantId();
        ZoneId zone = clock.zone(tenantId);
        LocalDate today = clock.today(tenantId);
        Instant from = (fromDate != null ? fromDate : today.minusDays(defaultRangeDays)).atStartOfDay(zone).toInstant();
        Instant to = (toDate != null ? toDate : today).plusDays(1).atStartOfDay(zone).toInstant();
        VisibleEmployees visible = accessScope.resolve(tenantId, AttendanceScopes.ALL, AttendanceScopes.TEAM);
        List<RawPunchLog> punches = visible.all()
            ? rawPunchRepository.findByTenantIdAndPunchTimestampUtcBetweenOrderByPunchTimestampUtcDesc(
                tenantId, from, to, PageRequest.of(0, rawPunchListLimit))
            : visible.ids().isEmpty() ? List.of()
            : rawPunchRepository.findByTenantIdAndEmployeeIdInAndPunchTimestampUtcBetweenOrderByPunchTimestampUtcDesc(
                tenantId, visible.ids(), from, to, PageRequest.of(0, rawPunchListLimit));
        Map<UUID, String> names = employees.names(tenantId, punches.stream().map(RawPunchLog::getEmployeeId).filter(id -> id != null).distinct().toList());
        return punches.stream().map(p -> AttendanceMapper.toPunchDto(p, p.getEmployeeId() != null ? names.getOrDefault(p.getEmployeeId(), "Unmapped") : "Unmapped")).toList();
    }

    @Transactional(readOnly = true)
    public Result<List<AttendanceAdjustmentDto>> getAdjustments(UUID recordId) {
        UUID tenantId = TenantContext.requireTenantId();
        AttendanceRecord record = recordRepository.findByIdAndTenantId(recordId, tenantId).orElse(null);
        if (record == null) {
            return Result.failure(DomainError.notFound("ATT-003", "Attendance record not found."));
        }
        if (!accessScope.resolve(tenantId, AttendanceScopes.ALL, AttendanceScopes.TEAM).canSee(record.getEmployeeId())) {
            return Result.failure(DomainError.forbidden("ATT-009", "Access to this attendance record is restricted."));
        }
        return Result.success(adjustmentRepository.findAllByTenantIdAndAttendanceRecordIdOrderByApprovedAtUtcDesc(tenantId, recordId).stream()
            .map(a -> new AttendanceAdjustmentDto(a.getId(), a.getAttendanceRecordId(), a.getRegularizationRequestId(),
                a.getOriginalFirstInUtc(), a.getOriginalLastOutUtc(), a.getOriginalStatus(), a.getCorrectedFirstInUtc(),
                a.getCorrectedLastOutUtc(), a.getCorrectedStatus(), a.getAdjustedByUserId(), a.getAdjustmentReason(), a.getApprovedAtUtc()))
            .toList());
    }

    @Transactional(readOnly = true)
    public List<RegularizationRequestDto> getRegularizations() {
        UUID tenantId = TenantContext.requireTenantId();
        VisibleEmployees visible = accessScope.resolve(tenantId, AttendanceScopes.ALL, AttendanceScopes.TEAM);
        List<AttendanceRegularizationRequest> rows = visible.all()
            ? regularizationRepository.findByTenantIdOrderByCreatedAtUtcDesc(
                tenantId, PageRequest.of(0, workflowListLimit))
            : visible.ids().isEmpty() ? List.of() : regularizationRepository.findByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(
                tenantId, visible.ids(), PageRequest.of(0, workflowListLimit));
        Map<UUID, EmployeeSummary> people = index(employees.findAll(tenantId, rows.stream().map(AttendanceRegularizationRequest::getEmployeeId).distinct().toList()));
        return rows.stream().map(r -> AttendanceMapper.toRegularizationDto(r, people.get(r.getEmployeeId()))).toList();
    }

    // ---- Module API (payroll, analytics) -----------------------------------------------------

    /** Records for a tenant in [from, to] without interval details (bulk reporting). */
    @Transactional(readOnly = true)
    public List<AttendanceRecordDto> recordsBetween(UUID tenantId, LocalDate from, LocalDate to) {
        List<AttendanceRecord> rows = recordRepository.findAllByTenantIdAndAttendanceDateBetween(tenantId, from, to);
        Map<UUID, EmployeeSummary> people = index(employees.listAll(tenantId));
        Map<UUID, String> deptNames = organization.departmentNames(tenantId);
        Map<UUID, String> branchNames = organization.branchNames(tenantId);
        return rows.stream().map(r -> AttendanceMapper.toRecordDto(r, people.get(r.getEmployeeId()), deptNames, branchNames, List.of())).toList();
    }

    @Transactional(readOnly = true)
    public long countRegularizations(UUID tenantId, List<AttendanceEnums.RegularizationStatus> statuses) {
        return regularizationRepository.countByTenantIdAndStatusIn(tenantId, statuses);
    }

    private static Map<UUID, EmployeeSummary> index(List<EmployeeSummary> people) {
        return people.stream().collect(Collectors.toMap(EmployeeSummary::id, Function.identity(), (a, b) -> a));
    }

    private static Set<UUID> intersect(Set<UUID> a, Set<UUID> b) {
        Set<UUID> out = new HashSet<>(a);
        out.retainAll(b);
        return out;
    }
}
