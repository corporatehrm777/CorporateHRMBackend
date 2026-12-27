package com.hrm.api.analytics.controller;

import com.hrm.api.analytics.dto.AnalyticsDtos.AdminAnalyticsDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.EmployeeDashboardDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.HrDashboardDto;
import com.hrm.api.analytics.service.DashboardService;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.security.RequiresPermission;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboards")
public class DashboardsController {

    private final DashboardService dashboardService;

    public DashboardsController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/employee")
    @RequiresPermission(PermissionsCatalog.Attendance.READ_OWN)
    public EmployeeDashboardDto getEmployeeDashboard() {
        return dashboardService.getEmployeeDashboard();
    }

    @GetMapping("/hr")
    @RequiresPermission({PermissionsCatalog.Reports.VIEW_ALL, PermissionsCatalog.Employees.READ_ALL})
    public HrDashboardDto getHrDashboard(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return dashboardService.getHrDashboard(date);
    }

    @GetMapping("/admin")
    @RequiresPermission(PermissionsCatalog.Reports.VIEW_ALL)
    public AdminAnalyticsDto getAdminAnalytics(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return dashboardService.getAdminAnalytics(fromDate, toDate);
    }
}
