package com.hrm.api.analytics.service.report;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import com.hrm.api.leave.domain.LeaveEnums.LeaveApplicationStatus;
import com.hrm.api.leave.dto.LeaveDtos.LeaveApplicationDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveBalanceDto;
import com.hrm.api.leave.service.LeaveBalanceService;
import com.hrm.api.leave.service.LeaveQueryService;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Leave balance and leave application reports. */
@Component
public class LeaveReports implements ReportGenerator {

    private static final Set<ReportType> BALANCES = EnumSet.of(ReportType.LeaveBalanceReport, ReportType.LeaveUtilizationReport);

    private final LeaveQueryService leave;
    private final LeaveBalanceService balances;

    public LeaveReports(LeaveQueryService leave, LeaveBalanceService balances) {
        this.leave = leave;
        this.balances = balances;
    }

    @Override
    public String category() {
        return "Leave";
    }

    @Override
    public Set<ReportType> supports() {
        return EnumSet.of(ReportType.LeaveBalanceReport, ReportType.LeaveUtilizationReport, ReportType.LeaveHistory,
            ReportType.MonthlyLeaveReport, ReportType.DepartmentWiseLeave, ReportType.PendingLeaveReport);
    }

    @Override
    public ReportTable generate(ReportType type, ReportContext ctx) {
        if (BALANCES.contains(type)) {
            ReportTable table = ReportTable.of(List.of("EmployeeCode", "EmployeeName", "LeaveType", "Opening", "Used", "Pending", "Available"));
            for (LeaveBalanceDto b : balances.balancesForTenant(ctx.tenantId(), ctx.to().getYear())) {
                EmployeeProfileView e = ctx.employeesById().get(b.employeeId());
                if (e != null) {
                    table.add(e.employeeCode(), e.fullName(), b.leaveTypeCode(), b.openingBalance(), b.used(), b.pending(), b.available());
                }
            }
            return table;
        }
        ReportTable table = ReportTable.of(List.of("EmployeeCode", "EmployeeName", "Department", "LeaveType", "FromDate", "ToDate", "Days", "Status"));
        for (LeaveApplicationDto a : leave.applicationsOverlapping(ctx.tenantId(), ctx.from(), ctx.to())) {
            boolean pending = a.status() == LeaveApplicationStatus.PendingManager || a.status() == LeaveApplicationStatus.PendingHr;
            if (!ctx.inScope(a.employeeId()) || (type == ReportType.PendingLeaveReport && !pending)) {
                continue;
            }
            table.add(a.employeeCode(), a.employeeName(), a.departmentName(), a.leaveTypeCode(), a.fromDate(), a.toDate(), a.totalDays(), a.status());
        }
        return table;
    }
}
