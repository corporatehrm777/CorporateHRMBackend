package com.hrm.api.shared.security;

import java.util.List;

public final class RoleNames {

    public static final String SUPER_ADMIN = "SuperAdmin";
    public static final String COMPANY_ADMIN = "CompanyAdmin";
    public static final String HR_MANAGER = "HRManager";
    public static final String HR_EXECUTIVE = "HRExecutive";
    public static final String REPORTING_MANAGER = "ReportingManager";
    public static final String EMPLOYEE = "Employee";
    public static final String PAYROLL_FINANCE = "PayrollFinance";
    public static final String IT_ADMINISTRATOR = "ITAdministrator";

    public static final List<String> ALL = List.of(
        SUPER_ADMIN,
        COMPANY_ADMIN,
        HR_MANAGER,
        HR_EXECUTIVE,
        REPORTING_MANAGER,
        EMPLOYEE,
        PAYROLL_FINANCE,
        IT_ADMINISTRATOR
    );

    private RoleNames() {}
}
