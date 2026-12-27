package com.hrm.api.analytics.service;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportPreviewDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import com.hrm.api.analytics.service.report.ReportContext;
import com.hrm.api.analytics.service.report.ReportGenerator;
import com.hrm.api.analytics.service.report.ReportTable;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.service.EmployeeAccessScope;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.security.PermissionsCatalog.Reports;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shared.web.Csv;
import com.hrm.api.shared.web.EnumLabels;
import com.hrm.api.analytics.dto.AnalyticsDtos.ReportCatalogItemDto;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Report preview/export. Resolves the caller's visibility once (company-wide for reports.view.all,
 * own team for reports.view.team) and dispatches to the generator registered for the report type.
 */
@Service
public class ReportExportService {


    private final Map<ReportType, ReportGenerator> generators = new EnumMap<>(ReportType.class);
    private final EmployeeDirectory employees;
    private final EmployeeAccessScope accessScope;
    private final OrganizationDirectory organization;
    private final TenantClock clock;
    private final HrmProperties.Limits limits;

    public ReportExportService(List<ReportGenerator> generatorList, EmployeeDirectory employees, EmployeeAccessScope accessScope,
                               OrganizationDirectory organization, TenantClock clock, HrmProperties properties) {
        for (ReportGenerator generator : generatorList) {
            generator.supports().forEach(type -> generators.put(type, generator));
        }
        for (ReportType type : ReportType.values()) {
            if (!generators.containsKey(type)) {
                throw new IllegalStateException("No report generator registered for " + type);
            }
        }
        this.employees = employees;
        this.accessScope = accessScope;
        this.organization = organization;
        this.clock = clock;
        this.limits = properties.limits();
    }

    /** Reports available to the caller, labelled and grouped (drives the report screen). */
    public List<ReportCatalogItemDto> catalog() {
        return java.util.Arrays.stream(ReportType.values())
            .map(t -> new ReportCatalogItemDto(t, EnumLabels.humanize(t.name()), generators.get(t).category()))
            .toList();
    }

    @Transactional(readOnly = true)
    public ReportPreviewDto generate(ReportType type, LocalDate fromDate, LocalDate toDate, UUID branchId, UUID departmentId) {
        UUID tenantId = TenantContext.requireTenantId();
        LocalDate to = toDate != null ? toDate : clock.today(tenantId);
        LocalDate from = fromDate != null ? fromDate : to.minusDays(limits.defaultQueryRangeDays());
        if (from.isAfter(to) || from.plusDays(limits.maxReportRangeDays()).isBefore(to)) {
            throw new IllegalArgumentException("Report range must be ascending and at most " + limits.maxReportRangeDays() + " days.");
        }
        VisibleEmployees visible = accessScope.resolve(tenantId, List.of(Reports.VIEW_ALL), List.of(Reports.VIEW_TEAM));
        List<EmployeeProfileView> scoped = employees.profiles(tenantId, branchId, departmentId).stream()
            .filter(e -> visible.canSee(e.id())).toList();
        ReportContext ctx = new ReportContext(tenantId, from, to, visible.all(), scoped,
            scoped.stream().collect(Collectors.toMap(EmployeeProfileView::id, Function.identity())),
            organization.branchNames(tenantId), organization.departmentNames(tenantId), organization.designationTitles(tenantId));
        ReportTable table = generators.get(type).generate(type, ctx);
        return new ReportPreviewDto(type, EnumLabels.humanize(type.name()), from, to, table.columns(), table.rows(), table.rows().size());
    }

    public String toCsv(ReportPreviewDto report) {
        return Csv.write(report.columns(), report.rows().stream()
            .map(row -> report.columns().stream().map(c -> row.getOrDefault(c, "")).toList()).toList());
    }
}
