package com.hrm.api.employees.service;

import com.hrm.api.employees.domain.Employee;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDetailDto;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeListItemDto;
import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.repository.EmployeeRepository;
import com.hrm.api.employees.repository.EmployeeSearchRow;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog.Employees;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.web.PagedResult;
import com.hrm.api.shared.web.Paging;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Employee directory reads: indexed, paged search and profile retrieval with visibility rules. */
@Service
public class EmployeeQueryService {

    static final List<String> READ_ALL = List.of(Employees.READ_ALL);
    static final List<String> READ_TEAM = List.of(Employees.READ_TEAM);

    private final EmployeeRepository employeeRepository;
    private final EmployeeAccessScope accessScope;
    private final EmployeeDetailAssembler assembler;
    private final OrganizationDirectory organization;
    private final Paging paging;

    public EmployeeQueryService(
        EmployeeRepository employeeRepository,
        EmployeeAccessScope accessScope,
        EmployeeDetailAssembler assembler,
        OrganizationDirectory organization,
        Paging paging
    ) {
        this.employeeRepository = employeeRepository;
        this.accessScope = accessScope;
        this.assembler = assembler;
        this.organization = organization;
        this.paging = paging;
    }

    @Transactional(readOnly = true)
    public PagedResult<EmployeeListItemDto> search(
        String search, UUID branchId, UUID departmentId, UUID designationId,
        EmployeeEnums.EmploymentStatus status, int page, Integer pageSize
    ) {
        UUID tenantId = TenantContext.requireTenantId();
        VisibleEmployees visible = accessScope.resolve(tenantId, READ_ALL, READ_TEAM);
        Page<EmployeeSearchRow> rows = employeeRepository.search(
            tenantId, visible.all(), accessScope.hasTeamScope(READ_TEAM), CurrentUser.getEmployeeIdOrNull(),
            branchId, departmentId, designationId, status, toPrefixPattern(search),
            paging.of(page, pageSize, Sort.by("fullName")));

        Map<UUID, String> branches = organization.branchNames(tenantId);
        Map<UUID, String> departments = organization.departmentNames(tenantId);
        Map<UUID, String> designations = organization.designationTitles(tenantId);
        List<UUID> managerIds = rows.getContent().stream().map(EmployeeSearchRow::reportingManagerId).filter(Objects::nonNull).distinct().toList();
        Map<UUID, String> managers = managerIds.isEmpty() ? Map.of()
            : employeeRepository.findAllByTenantIdAndIdIn(tenantId, managerIds).stream()
                .collect(java.util.stream.Collectors.toMap(Employee::getId, Employee::getFullName));

        return PagedResult.from(rows, r -> new EmployeeListItemDto(
            r.id(), r.employeeCode(), r.fullName(), r.workEmail(), r.biometricEmployeeCode(),
            r.branchId(), branches.getOrDefault(r.branchId(), ""),
            r.departmentId(), departments.getOrDefault(r.departmentId(), ""),
            r.designationId(), designations.getOrDefault(r.designationId(), ""),
            r.reportingManagerId(), r.reportingManagerId() != null ? managers.getOrDefault(r.reportingManagerId(), "") : "",
            r.employmentType(), r.employmentStatus(), r.probationStatus(),
            r.joiningDate(), r.attendanceProcessingEnabled()));
    }

    @Transactional(readOnly = true)
    public Result<EmployeeDetailDto> getMe() {
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        if (employeeId == null) {
            return Result.failure(DomainError.notFound("EMP-001", "Current user is not linked to an employee profile."));
        }
        return getById(employeeId);
    }

    @Transactional(readOnly = true)
    public Result<EmployeeDetailDto> getById(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        Employee employee = employeeRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (employee == null) {
            return Result.failure(DomainError.notFound("EMP-002", "Employee not found."));
        }
        if (!accessScope.resolve(tenantId, READ_ALL, READ_TEAM).canSee(id)) {
            return Result.failure(DomainError.forbidden("EMP-003", "Access to this employee profile is restricted."));
        }
        return Result.success(assembler.toDetail(tenantId, employee));
    }

    /**
     * Lower-cases the term, escapes LIKE wildcards and builds a prefix pattern ({@code abc%}). The query compares
     * {@code lower(column)}, so matching is case-insensitive on every database regardless of collation
     * (PostgreSQL collations are case-sensitive); PostgreSQL indexes the same expressions (V10).
     */
    static String toPrefixPattern(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String escaped = search.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return escaped + "%";
    }
}
