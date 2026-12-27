package com.hrm.api.analytics.service.report;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Directory, joiners, leavers, birthdays, anniversaries and head-count reports. */
@Component
public class EmployeeReports implements ReportGenerator {

    @Override
    public String category() {
        return "Employee";
    }

    @Override
    public Set<ReportType> supports() {
        return Set.of(ReportType.EmployeeDirectory, ReportType.JoiningReport, ReportType.ExitReport, ReportType.BirthdayReport,
            ReportType.WorkAnniversaryReport, ReportType.DepartmentWiseEmployee, ReportType.BranchWiseEmployee);
    }

    @Override
    public ReportTable generate(ReportType type, ReportContext ctx) {
        return switch (type) {
            case DepartmentWiseEmployee -> headcount("Department", ctx, EmployeeProfileView::departmentId, ctx.departmentNames());
            case BranchWiseEmployee -> headcount("Branch", ctx, EmployeeProfileView::branchId, ctx.branchNames());
            default -> directory(type, ctx);
        };
    }

    private static ReportTable directory(ReportType type, ReportContext ctx) {
        ReportTable table = ReportTable.of(List.of("EmployeeCode", "FullName", "Email", "Branch", "Department", "Designation", "Date"));
        for (EmployeeProfileView e : ctx.employees()) {
            LocalDate date = switch (type) {
                case ExitReport -> e.exitDate();
                case BirthdayReport -> e.dateOfBirth();
                default -> e.joiningDate();
            };
            if (type == ReportType.ExitReport && date == null) {
                continue;
            }
            table.add(e.employeeCode(), e.fullName(), e.workEmail(), ctx.branchNames().getOrDefault(e.branchId(), ""),
                ctx.departmentNames().getOrDefault(e.departmentId(), ""), ctx.designationTitles().getOrDefault(e.designationId(), ""), date);
        }
        return table;
    }

    private static ReportTable headcount(String label, ReportContext ctx, Function<EmployeeProfileView, UUID> key, Map<UUID, String> names) {
        ReportTable table = ReportTable.of(List.of(label, "EmployeeCount"));
        Map<String, Long> counts = ctx.employees().stream()
            .collect(Collectors.groupingBy(e -> names.getOrDefault(key.apply(e), "Unknown"), TreeMap::new, Collectors.counting()));
        counts.forEach(table::add);
        return table;
    }
}
