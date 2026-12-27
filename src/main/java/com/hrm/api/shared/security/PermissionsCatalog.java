package com.hrm.api.shared.security;

import java.util.List;

public final class PermissionsCatalog {

    private PermissionsCatalog() {}

    public static final class Platform {
        public static final String MANAGE_SETTINGS = "platform.settings.manage";
    }

    public static final class Tenants {
        public static final String MANAGE = "tenants.manage";
        public static final String VIEW_USAGE = "tenants.usage.read";
    }

    public static final class Organization {
        public static final String READ = "organization.read";
        public static final String MANAGE = "organization.manage";
    }

    public static final class AccessControl {
        public static final String READ = "access.read";
        public static final String MANAGE = "access.manage";
        public static final String VIEW_AUDIT_LOGS = "audit.read";
    }

    public static final class Employees {
        public static final String READ_OWN = "employees.read.own";
        public static final String READ_TEAM = "employees.read.team";
        public static final String READ_ALL = "employees.read.all";
        public static final String WRITE = "employees.write";
        public static final String MANAGE_CONFIDENTIAL_DOCS = "employees.docs.confidential";
        public static final String MANAGE_ONBOARDING = "employees.onboarding.manage";
    }

    public static final class Shifts {
        public static final String READ = "shifts.read";
        public static final String MANAGE = "shifts.manage";
        public static final String ASSIGN = "shifts.assign";
    }

    public static final class Attendance {
        public static final String READ_OWN = "attendance.read.own";
        public static final String READ_TEAM = "attendance.read.team";
        public static final String READ_ALL = "attendance.read.all";
        public static final String REQUEST_REGULARIZATION = "attendance.regularize.request";
        public static final String REVIEW_TEAM_REGULARIZATION = "attendance.regularize.team";
        public static final String APPROVE_HR_REGULARIZATION = "attendance.regularize.hr";
        public static final String CORRECT = "attendance.correct";
        public static final String RECALCULATE = "attendance.recalculate";
        public static final String FINALIZE = "attendance.finalize";
    }

    public static final class Biometrics {
        public static final String READ = "biometrics.read";
        public static final String MANAGE = "biometrics.manage";
        public static final String TRIGGER_SYNC = "biometrics.sync";
    }

    public static final class Leave {
        public static final String APPLY = "leave.apply";
        public static final String READ_OWN = "leave.read.own";
        public static final String APPROVE_TEAM = "leave.approve.team";
        public static final String APPROVE_HR = "leave.approve.hr";
        public static final String MANAGE_POLICIES = "leave.policies.manage";
    }

    public static final class Holidays {
        public static final String READ = "holidays.read";
        public static final String MANAGE = "holidays.manage";
    }

    public static final class Communications {
        public static final String READ = "communications.read";
        public static final String MANAGE = "communications.manage";
    }

    public static final class Reports {
        public static final String VIEW_OWN = "reports.view.own";
        public static final String VIEW_TEAM = "reports.view.team";
        public static final String VIEW_ALL = "reports.view.all";
        public static final String EXPORT = "reports.export";
    }

    public static final class Payroll {
        public static final String READ = "payroll.read";
        public static final String MANAGE = "payroll.manage";
        public static final String APPROVE = "payroll.approve";
        public static final String READ_OWN = "payroll.payslips.own";
    }

    public static final class Recruitment {
        public static final String READ = "recruitment.read";
        public static final String MANAGE = "recruitment.manage";
        public static final String INTERVIEW = "recruitment.interview";
    }

    public static final class Performance {
        public static final String OWN = "performance.own";
        public static final String TEAM = "performance.team";
        public static final String MANAGE = "performance.manage";
    }

    public static final class Expenses {
        public static final String SUBMIT = "expenses.submit";
        public static final String APPROVE_TEAM = "expenses.approve.team";
        public static final String APPROVE_FINANCE = "expenses.approve.finance";
        public static final String MANAGE = "expenses.manage";
    }

    public static final class Assets {
        public static final String READ_OWN = "assets.read.own";
        public static final String MANAGE = "assets.manage";
    }

    public static final class Training {
        public static final String READ = "training.read";
        public static final String MANAGE = "training.manage";
    }

    public static final class Helpdesk {
        public static final String RAISE = "helpdesk.raise";
        public static final String AGENT = "helpdesk.agent";
        public static final String MANAGE = "helpdesk.manage";
    }

    public static final class Workforce {
        public static final String READ = "workforce.read";
        public static final String MANAGE = "workforce.manage";
    }

    public static final class Assistant {
        public static final String USE = "assistant.use";
        public static final String MANAGE_KNOWLEDGE = "assistant.knowledge.manage";
    }

    public record PermissionDef(String code, String module, String description) {}

    public static List<PermissionDef> getAll() {
        return List.of(
            new PermissionDef(Platform.MANAGE_SETTINGS, "Platform", "Configure global platform settings (password, lockout, defaults)"),
            new PermissionDef(Tenants.MANAGE, "Tenants", "Create, update, and activate/deactivate companies"),
            new PermissionDef(Tenants.VIEW_USAGE, "Tenants", "View platform activity and tenant usage"),
            new PermissionDef(Organization.READ, "Organization", "View branches, states, departments, and designations"),
            new PermissionDef(Organization.MANAGE, "Organization", "Manage branches, states, departments, and designations"),
            new PermissionDef(AccessControl.READ, "AccessControl", "View users, roles, and permission assignments"),
            new PermissionDef(AccessControl.MANAGE, "AccessControl", "Create and modify roles, permissions, and user roles"),
            new PermissionDef(AccessControl.VIEW_AUDIT_LOGS, "AccessControl", "View immutable system audit logs"),
            new PermissionDef(Employees.READ_OWN, "Employees", "View own profile and non-confidential documents"),
            new PermissionDef(Employees.READ_TEAM, "Employees", "View assigned reporting team profiles"),
            new PermissionDef(Employees.READ_ALL, "Employees", "View and search all company employees"),
            new PermissionDef(Employees.WRITE, "Employees", "Create, update, transfer, and upload documents for employees"),
            new PermissionDef(Employees.MANAGE_CONFIDENTIAL_DOCS, "Employees", "Access and manage confidential employee documents"),
            new PermissionDef(Employees.MANAGE_ONBOARDING, "Employees", "Execute employee onboarding and offboarding workflows"),
            new PermissionDef(Shifts.READ, "Shifts", "View shift definitions and assignments"),
            new PermissionDef(Shifts.MANAGE, "Shifts", "Create, update, and deactivate shift templates and policies"),
            new PermissionDef(Shifts.ASSIGN, "Shifts", "Assign company, branch, department, and individual shifts"),
            new PermissionDef(Attendance.READ_OWN, "Attendance", "View personal attendance records and punch timings"),
            new PermissionDef(Attendance.READ_TEAM, "Attendance", "View reporting team attendance records"),
            new PermissionDef(Attendance.READ_ALL, "Attendance", "View all company attendance and raw punch logs"),
            new PermissionDef(Attendance.REQUEST_REGULARIZATION, "Attendance", "Submit attendance regularization requests"),
            new PermissionDef(Attendance.REVIEW_TEAM_REGULARIZATION, "Attendance", "Review team regularization requests"),
            new PermissionDef(Attendance.APPROVE_HR_REGULARIZATION, "Attendance", "Final HR approval on attendance regularizations"),
            new PermissionDef(Attendance.CORRECT, "Attendance", "Directly correct attendance with audit history"),
            new PermissionDef(Attendance.RECALCULATE, "Attendance", "Explicitly recalculate finalized attendance"),
            new PermissionDef(Attendance.FINALIZE, "Attendance", "Finalize (lock) attendance for a period"),
            new PermissionDef(Biometrics.READ, "Biometrics", "View biometric devices, configurations, and sync logs"),
            new PermissionDef(Biometrics.MANAGE, "Biometrics", "Configure biometric machines and encrypted API credentials"),
            new PermissionDef(Biometrics.TRIGGER_SYNC, "Biometrics", "Trigger manual biometric synchronization and retries"),
            new PermissionDef(Leave.APPLY, "Leave", "Apply for leave and cancel pending requests"),
            new PermissionDef(Leave.READ_OWN, "Leave", "View personal leave balances and applications"),
            new PermissionDef(Leave.APPROVE_TEAM, "Leave", "Approve or reject reporting team leave requests"),
            new PermissionDef(Leave.APPROVE_HR, "Leave", "HR approval and processing on leave requests"),
            new PermissionDef(Leave.MANAGE_POLICIES, "Leave", "Configure leave types, policies, and employee balances"),
            new PermissionDef(Holidays.READ, "Holidays", "View applicable company, state, and branch holidays"),
            new PermissionDef(Holidays.MANAGE, "Holidays", "Configure holiday calendars and branch mappings"),
            new PermissionDef(Communications.READ, "Communications", "View announcements, notifications, birthdays, and events"),
            new PermissionDef(Communications.MANAGE, "Communications", "Publish announcements and company events"),
            new PermissionDef(Reports.VIEW_OWN, "Reports", "View personal attendance and leave summaries"),
            new PermissionDef(Reports.VIEW_TEAM, "Reports", "View team reports and analytics"),
            new PermissionDef(Reports.VIEW_ALL, "Reports", "View HR and company-wide analytics and all reports"),
            new PermissionDef(Reports.EXPORT, "Reports", "Export CSV/JSON reports"),
            new PermissionDef(Payroll.READ, "Payroll", "View payroll runs, payslips and payroll exports of all employees"),
            new PermissionDef(Payroll.MANAGE, "Payroll", "Configure payroll rules, salary structures, salaries and calculate runs"),
            new PermissionDef(Payroll.APPROVE, "Payroll", "Approve and disburse payroll runs (publishes payslips)"),
            new PermissionDef(Payroll.READ_OWN, "Payroll", "View own published payslips"),
            new PermissionDef(Recruitment.READ, "Recruitment", "View job openings, candidates and hiring pipelines"),
            new PermissionDef(Recruitment.MANAGE, "Recruitment", "Manage openings, candidates, stages, offers and hiring"),
            new PermissionDef(Recruitment.INTERVIEW, "Recruitment", "Record feedback for interviews assigned to oneself"),
            new PermissionDef(Performance.OWN, "Performance", "Manage own goals and submit self reviews"),
            new PermissionDef(Performance.TEAM, "Performance", "Set team goals and submit manager reviews for direct reports"),
            new PermissionDef(Performance.MANAGE, "Performance", "Run review cycles and view all goals and reviews"),
            new PermissionDef(Expenses.SUBMIT, "Expenses", "Submit and track own expense claims"),
            new PermissionDef(Expenses.APPROVE_TEAM, "Expenses", "Approve or reject reporting team expense claims"),
            new PermissionDef(Expenses.APPROVE_FINANCE, "Expenses", "Final finance approval and reimbursement of claims"),
            new PermissionDef(Expenses.MANAGE, "Expenses", "Configure expense categories and limits"),
            new PermissionDef(Assets.READ_OWN, "Assets", "View assets assigned to oneself"),
            new PermissionDef(Assets.MANAGE, "Assets", "Manage asset inventory, categories, assignments and returns"),
            new PermissionDef(Training.READ, "Training", "View the training catalog and enroll in sessions"),
            new PermissionDef(Training.MANAGE, "Training", "Manage courses, sessions, enrollments and completion"),
            new PermissionDef(Helpdesk.RAISE, "Helpdesk", "Raise and follow own helpdesk tickets"),
            new PermissionDef(Helpdesk.AGENT, "Helpdesk", "Work the helpdesk queue: assign, respond and resolve tickets"),
            new PermissionDef(Helpdesk.MANAGE, "Helpdesk", "Configure helpdesk categories and service levels"),
            new PermissionDef(Workforce.READ, "Workforce", "View workforce plans and advanced HR analytics"),
            new PermissionDef(Workforce.MANAGE, "Workforce", "Create and change headcount plans"),
            new PermissionDef(Assistant.USE, "Assistant", "Ask the HR assistant about own data and published policies"),
            new PermissionDef(Assistant.MANAGE_KNOWLEDGE, "Assistant", "Publish and maintain HR knowledge articles")
        );
    }
}
