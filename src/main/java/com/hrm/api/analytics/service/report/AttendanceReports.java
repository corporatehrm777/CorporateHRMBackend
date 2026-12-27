package com.hrm.api.analytics.service.report;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import com.hrm.api.attendance.domain.AttendanceEnums.AttendanceStatus;
import com.hrm.api.attendance.domain.AttendanceStatusRules;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.attendance.service.AttendanceQueryService;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Day-level attendance reports and grouped (branch/department/shift) summaries. */
@Component
public class AttendanceReports implements ReportGenerator {

    private static final Set<ReportType> GROUPED = EnumSet.of(ReportType.BranchWiseAttendance, ReportType.DepartmentWiseAttendance, ReportType.ShiftWiseAttendance);

    private final AttendanceQueryService attendance;

    public AttendanceReports(AttendanceQueryService attendance) {
        this.attendance = attendance;
    }

    @Override
    public String category() {
        return "Attendance";
    }

    @Override
    public Set<ReportType> supports() {
        return EnumSet.of(ReportType.DailyAttendance, ReportType.MonthlyAttendance, ReportType.EmployeeAttendanceHistory,
            ReportType.LateArrivalReport, ReportType.EarlyDepartureReport, ReportType.MissingPunchReport, ReportType.AbsentEmployeeReport,
            ReportType.AttendanceExceptionReport, ReportType.BranchWiseAttendance, ReportType.DepartmentWiseAttendance,
            ReportType.ShiftWiseAttendance);
    }

    @Override
    public ReportTable generate(ReportType type, ReportContext ctx) {
        List<AttendanceRecordDto> records = attendance.recordsBetween(ctx.tenantId(), ctx.from(), ctx.to()).stream()
            .filter(r -> ctx.inScope(r.employeeId()))
            .sorted(Comparator.comparing(AttendanceRecordDto::attendanceDate).reversed().thenComparing(AttendanceRecordDto::employeeName))
            .toList();
        return GROUPED.contains(type) ? grouped(type, ctx, records) : detail(type, records);
    }

    private static ReportTable detail(ReportType type, List<AttendanceRecordDto> records) {
        Predicate<AttendanceRecordDto> include = switch (type) {
            case LateArrivalReport -> AttendanceRecordDto::isLateArrival;
            case EarlyDepartureReport -> AttendanceRecordDto::isEarlyDeparture;
            case MissingPunchReport -> AttendanceRecordDto::hasMissingPunch;
            case AbsentEmployeeReport -> r -> r.status() == AttendanceStatus.Absent;
            case AttendanceExceptionReport -> r -> r.hasConfigurationException() || r.hasInvalidSequence() || r.hasMissingPunch();
            default -> r -> true;
        };
        ReportTable table = ReportTable.of(List.of("Date", "EmployeeCode", "EmployeeName", "Branch", "Department", "Shift", "Status",
            "NetMinutes", "LateMinutes"));
        records.stream().filter(include).forEach(r -> table.add(r.attendanceDate(), r.employeeCode(), r.employeeName(), r.branchName(),
            r.departmentName(), r.shiftNameSnapshot(), r.status(), r.netWorkingMinutes(), r.lateMinutes()));
        return table;
    }

    private static ReportTable grouped(ReportType type, ReportContext ctx, List<AttendanceRecordDto> records) {
        Map<String, List<AttendanceRecordDto>> groups = records.stream().collect(Collectors.groupingBy(r -> switch (type) {
            case BranchWiseAttendance -> ctx.branchOf(r.employeeId());
            case DepartmentWiseAttendance -> ctx.departmentOf(r.employeeId());
            default -> r.shiftNameSnapshot() == null ? "" : r.shiftNameSnapshot();
        }, TreeMap::new, Collectors.toList()));
        ReportTable table = ReportTable.of(List.of("Group", "TotalRecords", "Present", "Absent", "Late"));
        groups.forEach((group, list) -> table.add(group, list.size(),
            list.stream().filter(r -> AttendanceStatusRules.countsAsPresent(r.status())).count(),
            list.stream().filter(r -> r.status() == AttendanceStatus.Absent).count(),
            list.stream().filter(AttendanceRecordDto::isLateArrival).count()));
        return table;
    }
}
