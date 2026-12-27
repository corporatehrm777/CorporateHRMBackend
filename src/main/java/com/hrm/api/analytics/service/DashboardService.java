package com.hrm.api.analytics.service;

import static com.hrm.api.attendance.domain.AttendanceStatusRules.countsAsPresent;
import static com.hrm.api.attendance.domain.AttendanceStatusRules.round1;

import com.hrm.api.analytics.dto.AnalyticsDtos.AdminAnalyticsDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.BranchAttendanceStatDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.DailyTrendPointDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.DepartmentStatDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.EmployeeDashboardDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.HrDashboardDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.LeaveUtilizationStatDto;
import com.hrm.api.attendance.domain.AttendanceEnums.AttendanceStatus;
import com.hrm.api.attendance.domain.AttendanceEnums.RegularizationStatus;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.attendance.service.AttendanceQueryService;
import com.hrm.api.communications.dto.CommunicationDtos.CelebrationItemDto;
import com.hrm.api.communications.service.CommunicationService;
import com.hrm.api.employees.domain.EmployeeEnums.EmploymentStatus;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.holidays.dto.HolidayDtos.ApplicableHolidayDto;
import com.hrm.api.holidays.service.HolidayService;
import com.hrm.api.leave.domain.LeaveEnums.LeaveApplicationStatus;
import com.hrm.api.leave.dto.LeaveDtos.LeaveBalanceDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveTypeDto;
import com.hrm.api.leave.service.LeaveBalanceService;
import com.hrm.api.leave.service.LeaveQueryService;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.time.TenantClock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-model aggregation for the employee, HR and admin dashboards; composes other modules' query APIs. */
@Service
public class DashboardService {

    private static final List<LeaveApplicationStatus> PENDING_LEAVE = List.of(LeaveApplicationStatus.PendingManager, LeaveApplicationStatus.PendingHr);

    private final AttendanceQueryService attendance;
    private final LeaveQueryService leave;
    private final LeaveBalanceService leaveBalances;
    private final EmployeeDirectory employees;
    private final OrganizationDirectory organization;
    private final CommunicationService communications;
    private final HolidayService holidays;
    private final TenantClock clock;
    private final HrmProperties.Dashboard settings;

    public DashboardService(
        AttendanceQueryService attendance,
        LeaveQueryService leave,
        LeaveBalanceService leaveBalances,
        EmployeeDirectory employees,
        OrganizationDirectory organization,
        CommunicationService communications,
        HolidayService holidays,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.attendance = attendance;
        this.leave = leave;
        this.leaveBalances = leaveBalances;
        this.employees = employees;
        this.organization = organization;
        this.communications = communications;
        this.holidays = holidays;
        this.clock = clock;
        this.settings = properties.dashboard();
    }

    @Transactional(readOnly = true)
    public EmployeeDashboardDto getEmployeeDashboard() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        LocalDate today = clock.today(tenantId);
        List<AttendanceRecordDto> recent = employeeId != null
            ? attendance.getRecords(today.minusDays(settings.attendanceHistoryDays()), today, employeeId, null, null, 1, settings.attendanceHistoryDays() + 1).items()
            : List.of();
        AttendanceRecordDto todayRecord = recent.stream().filter(r -> today.equals(r.attendanceDate())).findFirst().orElse(null);
        int pendingLeave = employeeId == null ? 0
            : (int) leave.applicationsForEmployee(tenantId, employeeId).stream().filter(a -> PENDING_LEAVE.contains(a.status())).count();
        List<CelebrationItemDto> celebrations = communications.getCelebrationsForTenant(tenantId, settings.celebrationsDaysAhead(), null, null);
        List<ApplicableHolidayDto> upcomingHolidays = holidays.getApplicableHolidays(tenantId, employeeId, today.getYear()).stream()
            .filter(h -> !h.holidayDate().isBefore(today)).limit(settings.upcomingItems()).toList();
        return new EmployeeDashboardDto(today, todayRecord,
            employeeId != null ? leaveBalances.balancesForEmployee(tenantId, employeeId, today.getYear()) : List.of(),
            pendingLeave, upcomingHolidays, ofType(celebrations, "Birthday"), ofType(celebrations, "WorkAnniversary"),
            communications.getAnnouncements().stream().limit(settings.upcomingItems()).toList(),
            communications.getEvents().stream().filter(e -> !e.eventDate().isBefore(today)).limit(settings.upcomingItems()).toList(),
            recent);
    }

    @Transactional(readOnly = true)
    public HrDashboardDto getHrDashboard(LocalDate date) {
        UUID tenantId = TenantContext.requireTenantId();
        LocalDate target = date != null ? date : clock.today(tenantId);
        List<EmployeeProfileView> people = employees.profiles(tenantId, null, null);
        int activeCount = (int) people.stream()
            .filter(p -> p.employmentStatus() == EmploymentStatus.Active || p.employmentStatus() == EmploymentStatus.OnNotice).count();
        List<AttendanceRecordDto> day = attendance.recordsBetween(tenantId, target, target);
        List<CelebrationItemDto> celebrations = communications.getCelebrationsForTenant(tenantId, settings.celebrationsDaysAhead(), null, null);
        List<ApplicableHolidayDto> upcomingHolidays = holidays.getApplicableHolidays(tenantId, null, target.getYear()).stream()
            .filter(h -> !h.holidayDate().isBefore(target)).limit(settings.upcomingItems()).toList();
        return new HrDashboardDto(target, people.size(), activeCount,
            count(day, r -> countsAsPresent(r.status())), count(day, r -> r.status() == AttendanceStatus.Absent),
            count(day, r -> r.status() == AttendanceStatus.Leave), count(day, r -> r.status() == AttendanceStatus.WorkFromHome),
            count(day, AttendanceRecordDto::isLateArrival), count(day, AttendanceRecordDto::isEarlyDeparture),
            count(day, AttendanceRecordDto::hasMissingPunch),
            (int) leave.countByStatus(tenantId, PENDING_LEAVE),
            (int) attendance.countRegularizations(tenantId, List.of(RegularizationStatus.Pending, RegularizationStatus.ManagerApproved)),
            ofType(celebrations, "Birthday"), ofType(celebrations, "WorkAnniversary"), upcomingHolidays,
            departmentStats(tenantId, people, day), branchStats(tenantId, people, day), trends(tenantId, target.minusDays(settings.trendDays() - 1L), target));
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsDto getAdminAnalytics(LocalDate fromDate, LocalDate toDate) {
        UUID tenantId = TenantContext.requireTenantId();
        LocalDate to = toDate != null ? toDate : clock.today(tenantId);
        LocalDate from = fromDate != null ? fromDate : to.minusDays(settings.analyticsDefaultRangeDays() - 1L);
        List<EmployeeProfileView> people = employees.profiles(tenantId, null, null);
        List<AttendanceRecordDto> records = attendance.recordsBetween(tenantId, from, to);
        int total = records.size();
        long present = count(records, r -> countsAsPresent(r.status()));
        long absent = count(records, r -> r.status() == AttendanceStatus.Absent);
        long late = count(records, AttendanceRecordDto::isLateArrival);

        List<LeaveBalanceDto> balances = leaveBalances.balancesForTenant(tenantId, to.getYear());
        List<LeaveUtilizationStatDto> leaveStats = leave.leaveTypes(tenantId).stream()
            .sorted(Comparator.comparing(LeaveTypeDto::name))
            .map(type -> {
                List<LeaveBalanceDto> rows = balances.stream().filter(b -> type.id().equals(b.leaveTypeId())).toList();
                double entitled = rows.stream().mapToDouble(b -> b.openingBalance().add(b.accrued()).doubleValue()).sum();
                double used = rows.stream().mapToDouble(b -> b.used().doubleValue()).sum();
                double pending = rows.stream().mapToDouble(b -> b.pending().doubleValue()).sum();
                return new LeaveUtilizationStatDto(type.code(), type.name(), round1(entitled), round1(used), round1(pending),
                    entitled > 0 ? round1(used * 100.0 / entitled) : 0.0);
            }).toList();

        return new AdminAnalyticsDto(from, to, people.size(), people.size(),
            total > 0 ? round1(present * 100.0 / total) : 0.0, total > 0 ? round1(absent * 100.0 / total) : 0.0,
            present > 0 ? round1(late * 100.0 / present) : 0.0,
            departmentStats(tenantId, people, records), branchStats(tenantId, people, records), trends(tenantId, from, to), leaveStats);
    }

    private List<DepartmentStatDto> departmentStats(UUID tenantId, List<EmployeeProfileView> people, List<AttendanceRecordDto> records) {
        Map<UUID, UUID> departmentOf = people.stream().collect(Collectors.toMap(EmployeeProfileView::id, EmployeeProfileView::departmentId));
        return sortedByName(organization.departmentNames(tenantId)).stream().map(d -> new DepartmentStatDto(d.getKey(), d.getValue(),
                (int) people.stream().filter(p -> d.getKey().equals(p.departmentId())).count(),
                count(records, r -> d.getKey().equals(departmentOf.get(r.employeeId())) && countsAsPresent(r.status())),
                count(records, r -> d.getKey().equals(departmentOf.get(r.employeeId())) && r.status() == AttendanceStatus.Leave)))
            .toList();
    }

    private List<BranchAttendanceStatDto> branchStats(UUID tenantId, List<EmployeeProfileView> people, List<AttendanceRecordDto> records) {
        Map<UUID, UUID> branchOf = people.stream().collect(Collectors.toMap(EmployeeProfileView::id, EmployeeProfileView::branchId));
        return sortedByName(organization.branchNames(tenantId)).stream().map(b -> {
            List<AttendanceRecordDto> inBranch = records.stream().filter(r -> b.getKey().equals(branchOf.get(r.employeeId()))).toList();
            int present = count(inBranch, r -> countsAsPresent(r.status()));
            return new BranchAttendanceStatDto(b.getKey(), b.getValue(),
                (int) people.stream().filter(p -> b.getKey().equals(p.branchId())).count(), present,
                count(inBranch, r -> r.status() == AttendanceStatus.Absent), count(inBranch, AttendanceRecordDto::isLateArrival),
                inBranch.isEmpty() ? 0.0 : round1(present * 100.0 / inBranch.size()));
        }).toList();
    }

    private List<DailyTrendPointDto> trends(UUID tenantId, LocalDate from, LocalDate to) {
        Map<LocalDate, List<AttendanceRecordDto>> byDate = attendance.recordsBetween(tenantId, from, to).stream()
            .collect(Collectors.groupingBy(AttendanceRecordDto::attendanceDate));
        List<DailyTrendPointDto> out = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            List<AttendanceRecordDto> day = byDate.getOrDefault(d, List.of());
            out.add(new DailyTrendPointDto(d, count(day, r -> r.status() == AttendanceStatus.Present),
                count(day, r -> r.status() == AttendanceStatus.Absent), count(day, r -> r.status() == AttendanceStatus.Leave),
                count(day, AttendanceRecordDto::isLateArrival), count(day, r -> r.status() == AttendanceStatus.HalfDay)));
        }
        return out;
    }

    private static List<Map.Entry<UUID, String>> sortedByName(Map<UUID, String> names) {
        return names.entrySet().stream().sorted(Map.Entry.comparingByValue()).toList();
    }

    private static <T> int count(List<T> items, Predicate<T> predicate) {
        return (int) items.stream().filter(predicate).count();
    }

    private List<CelebrationItemDto> ofType(List<CelebrationItemDto> items, String type) {
        return items.stream().filter(c -> type.equals(c.celebrationType())).limit(settings.upcomingItems()).toList();
    }
}
