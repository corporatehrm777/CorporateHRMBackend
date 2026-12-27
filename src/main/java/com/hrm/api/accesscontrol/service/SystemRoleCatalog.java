package com.hrm.api.accesscontrol.service;

import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.security.PermissionsCatalog.AccessControl;
import com.hrm.api.shared.security.PermissionsCatalog.Assets;
import com.hrm.api.shared.security.PermissionsCatalog.Assistant;
import com.hrm.api.shared.security.PermissionsCatalog.Attendance;
import com.hrm.api.shared.security.PermissionsCatalog.Biometrics;
import com.hrm.api.shared.security.PermissionsCatalog.Communications;
import com.hrm.api.shared.security.PermissionsCatalog.Employees;
import com.hrm.api.shared.security.PermissionsCatalog.Expenses;
import com.hrm.api.shared.security.PermissionsCatalog.Helpdesk;
import com.hrm.api.shared.security.PermissionsCatalog.Holidays;
import com.hrm.api.shared.security.PermissionsCatalog.Leave;
import com.hrm.api.shared.security.PermissionsCatalog.Organization;
import com.hrm.api.shared.security.PermissionsCatalog.Payroll;
import com.hrm.api.shared.security.PermissionsCatalog.Performance;
import com.hrm.api.shared.security.PermissionsCatalog.Recruitment;
import com.hrm.api.shared.security.PermissionsCatalog.Reports;
import com.hrm.api.shared.security.PermissionsCatalog.Shifts;
import com.hrm.api.shared.security.PermissionsCatalog.Training;
import com.hrm.api.shared.security.PermissionsCatalog.Workforce;
import com.hrm.api.shared.security.RoleNames;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Default permission sets of the system roles described in SRS section 3. They are templates:
 * companies create their own roles and change role permissions through the access-control API.
 */
public final class SystemRoleCatalog {

    private SystemRoleCatalog() {}

    public record SystemRole(String name, String description, Set<String> permissions) {}

    private static final Set<String> PLATFORM_ONLY = Set.of(
        PermissionsCatalog.Tenants.MANAGE, PermissionsCatalog.Tenants.VIEW_USAGE, PermissionsCatalog.Platform.MANAGE_SETTINGS);

    private static final List<String> EMPLOYEE_SELF_SERVICE = List.of(
        Employees.READ_OWN, Shifts.READ, Attendance.READ_OWN, Attendance.REQUEST_REGULARIZATION,
        Leave.APPLY, Leave.READ_OWN, Holidays.READ, Communications.READ, Reports.VIEW_OWN,
        Payroll.READ_OWN, Performance.OWN, Expenses.SUBMIT, Assets.READ_OWN, Training.READ, Helpdesk.RAISE, Assistant.USE);

    public static List<SystemRole> all() {
        Set<String> every = PermissionsCatalog.getAll().stream().map(PermissionsCatalog.PermissionDef::code)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, SystemRole> roles = new LinkedHashMap<>();
        put(roles, RoleNames.SUPER_ADMIN, "Platform owner: companies, platform settings, audit logs", every);
        put(roles, RoleNames.COMPANY_ADMIN, "Company structure, users, roles, policies and analytics",
            every.stream().filter(c -> !PLATFORM_ONLY.contains(c)).collect(Collectors.toSet()));
        put(roles, RoleNames.HR_MANAGER, "Employees, attendance, shifts, leave, holidays, talent and announcements", union(EMPLOYEE_SELF_SERVICE, List.of(
            Organization.READ, Employees.READ_TEAM, Employees.READ_ALL, Employees.WRITE, Employees.MANAGE_CONFIDENTIAL_DOCS,
            Employees.MANAGE_ONBOARDING, Shifts.MANAGE, Shifts.ASSIGN, Attendance.READ_TEAM, Attendance.READ_ALL,
            Attendance.REVIEW_TEAM_REGULARIZATION, Attendance.APPROVE_HR_REGULARIZATION, Attendance.CORRECT,
            Attendance.RECALCULATE, Attendance.FINALIZE, Biometrics.READ, Biometrics.TRIGGER_SYNC, Leave.APPROVE_TEAM,
            Leave.APPROVE_HR, Leave.MANAGE_POLICIES, Holidays.MANAGE, Communications.MANAGE, Reports.VIEW_TEAM,
            Reports.VIEW_ALL, Reports.EXPORT, Payroll.READ, Recruitment.READ, Recruitment.MANAGE, Recruitment.INTERVIEW,
            Performance.TEAM, Performance.MANAGE, Expenses.APPROVE_TEAM, Assets.MANAGE, Training.MANAGE, Helpdesk.AGENT,
            Helpdesk.MANAGE, Workforce.READ, Workforce.MANAGE, Assistant.MANAGE_KNOWLEDGE)));
        put(roles, RoleNames.HR_EXECUTIVE, "Employee records, documents, attendance monitoring, leave processing and recruiting", union(EMPLOYEE_SELF_SERVICE, List.of(
            Organization.READ, Employees.READ_ALL, Employees.WRITE, Attendance.READ_ALL, Attendance.CORRECT,
            Leave.APPROVE_HR, Reports.VIEW_ALL, Recruitment.READ, Recruitment.MANAGE, Recruitment.INTERVIEW,
            Training.MANAGE, Helpdesk.AGENT)));
        put(roles, RoleNames.REPORTING_MANAGER, "Team attendance, leave and expense approvals, goals, reviews and team reports", union(EMPLOYEE_SELF_SERVICE, List.of(
            Organization.READ, Employees.READ_TEAM, Attendance.READ_TEAM, Attendance.REVIEW_TEAM_REGULARIZATION,
            Leave.APPROVE_TEAM, Reports.VIEW_TEAM, Performance.TEAM, Expenses.APPROVE_TEAM, Recruitment.INTERVIEW)));
        put(roles, RoleNames.EMPLOYEE, "Employee self-service", Set.copyOf(EMPLOYEE_SELF_SERVICE));
        put(roles, RoleNames.PAYROLL_FINANCE, "Payroll processing, expense reimbursement and attendance/leave exports", union(EMPLOYEE_SELF_SERVICE, List.of(
            Organization.READ, Employees.READ_ALL, Attendance.READ_ALL, Reports.VIEW_ALL, Reports.EXPORT,
            Payroll.READ, Payroll.MANAGE, Payroll.APPROVE, Expenses.APPROVE_FINANCE, Expenses.MANAGE)));
        put(roles, RoleNames.IT_ADMINISTRATOR, "Technical configuration, biometric integrations, assets and technical access", union(EMPLOYEE_SELF_SERVICE, List.of(
            Organization.READ, AccessControl.READ, AccessControl.MANAGE, AccessControl.VIEW_AUDIT_LOGS,
            Biometrics.READ, Biometrics.MANAGE, Biometrics.TRIGGER_SYNC, Assets.MANAGE, Helpdesk.AGENT)));
        return List.copyOf(roles.values());
    }

    private static void put(Map<String, SystemRole> roles, String name, String description, Set<String> permissions) {
        roles.put(name, new SystemRole(name, description, Set.copyOf(permissions)));
    }

    private static Set<String> union(List<String> a, List<String> b) {
        Set<String> out = new LinkedHashSet<>(a);
        out.addAll(b);
        return out;
    }
}
