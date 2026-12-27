package com.hrm.api.analytics.dto;

import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.communications.dto.CommunicationDtos.AnnouncementDto;
import com.hrm.api.communications.dto.CommunicationDtos.CelebrationItemDto;
import com.hrm.api.communications.dto.CommunicationDtos.CompanyEventDto;
import com.hrm.api.holidays.dto.HolidayDtos.ApplicableHolidayDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveBalanceDto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record ReportCatalogItemDto(ReportType type, String label, String category) {}

    public enum ReportType {
        EmployeeDirectory, JoiningReport, ExitReport, DepartmentWiseEmployee, BranchWiseEmployee,
        BirthdayReport, WorkAnniversaryReport,
        DailyAttendance, MonthlyAttendance, EmployeeAttendanceHistory, LateArrivalReport,
        EarlyDepartureReport, MissingPunchReport, AbsentEmployeeReport, BranchWiseAttendance,
        DepartmentWiseAttendance, BiometricSynchronization, ShiftWiseAttendance, AttendanceExceptionReport,
        LeaveHistory, LeaveBalanceReport, MonthlyLeaveReport, DepartmentWiseLeave,
        PendingLeaveReport, LeaveUtilizationReport
    }

    public record DepartmentStatDto(UUID departmentId, String departmentName, int employeeCount, int presentToday, int onLeaveToday) {}
    public record BranchAttendanceStatDto(UUID branchId, String branchName, int totalEmployees, int presentCount, int absentCount, int lateCount, double attendanceRatePercent) {}
    public record DailyTrendPointDto(LocalDate date, int presentCount, int absentCount, int leaveCount, int lateCount, int halfDayCount) {}
    public record LeaveUtilizationStatDto(String leaveTypeCode, String leaveTypeName, double totalEntitled, double totalUsed, double totalPending, double utilizationPercent) {}

    public record EmployeeDashboardDto(
        LocalDate today,
        AttendanceRecordDto todayAttendance,
        List<LeaveBalanceDto> leaveBalances,
        int pendingLeaveRequestsCount,
        List<ApplicableHolidayDto> upcomingHolidays,
        List<CelebrationItemDto> upcomingBirthdays,
        List<CelebrationItemDto> upcomingAnniversaries,
        List<AnnouncementDto> announcements,
        List<CompanyEventDto> upcomingEvents,
        List<AttendanceRecordDto> recentAttendanceHistory
    ) {}

    public record HrDashboardDto(
        LocalDate date,
        int totalEmployees,
        int activeEmployees,
        int presentEmployees,
        int absentEmployees,
        int employeesOnLeave,
        int employeesWfh,
        int lateArrivals,
        int earlyDepartures,
        int missingPunches,
        int pendingLeaveApprovals,
        int pendingAttendanceCorrections,
        List<CelebrationItemDto> upcomingBirthdays,
        List<CelebrationItemDto> upcomingAnniversaries,
        List<ApplicableHolidayDto> upcomingHolidays,
        List<DepartmentStatDto> departmentStatistics,
        List<BranchAttendanceStatDto> branchStatistics,
        List<DailyTrendPointDto> monthlyTrends
    ) {}

    public record AdminAnalyticsDto(
        LocalDate fromDate,
        LocalDate toDate,
        int totalStrength,
        int activeStrength,
        double averageAttendanceRatePercent,
        double absenteeismRatePercent,
        double lateArrivalRatePercent,
        List<DepartmentStatDto> departmentDistribution,
        List<BranchAttendanceStatDto> branchComparisons,
        List<DailyTrendPointDto> attendanceAndAbsenteeismTrends,
        List<LeaveUtilizationStatDto> leaveUtilization
    ) {}

    public record ReportPreviewDto(
        ReportType reportType,
        String title,
        LocalDate fromDate,
        LocalDate toDate,
        List<String> columns,
        List<Map<String, String>> rows,
        int totalRows
    ) {}
}
