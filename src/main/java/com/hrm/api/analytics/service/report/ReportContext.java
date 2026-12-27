package com.hrm.api.analytics.service.report;

import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Inputs shared by all generators. {@code employees} is already restricted to what the caller may
 * see (team or company), so every generator inherits the same authorization scope.
 */
public record ReportContext(
    UUID tenantId,
    LocalDate from,
    LocalDate to,
    boolean companyWide,
    List<EmployeeProfileView> employees,
    Map<UUID, EmployeeProfileView> employeesById,
    Map<UUID, String> branchNames,
    Map<UUID, String> departmentNames,
    Map<UUID, String> designationTitles
) {
    public String branchOf(UUID employeeId) {
        EmployeeProfileView e = employeesById.get(employeeId);
        return e == null ? "" : branchNames.getOrDefault(e.branchId(), "");
    }

    public String departmentOf(UUID employeeId) {
        EmployeeProfileView e = employeesById.get(employeeId);
        return e == null ? "" : departmentNames.getOrDefault(e.departmentId(), "");
    }

    public boolean inScope(UUID employeeId) {
        return employeesById.containsKey(employeeId);
    }
}
