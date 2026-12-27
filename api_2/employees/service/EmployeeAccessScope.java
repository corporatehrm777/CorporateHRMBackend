package com.hrm.api.employees.service;

import com.hrm.api.employees.domain.Employee;
import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.repository.EmployeeRepository;
import com.hrm.api.shared.security.CurrentUser;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Single implementation of "which employees may the caller see" (own / direct team / everyone),
 * reused by employees, attendance, leave and analytics instead of four copies.
 */
@Service
public class EmployeeAccessScope {

    private final EmployeeRepository employeeRepository;

    public EmployeeAccessScope(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    /**
     * @param allPermissions  any of these grants visibility of every employee in the tenant
     * @param teamPermissions any of these adds the caller's direct reports
     */
    @Transactional(readOnly = true)
    public VisibleEmployees resolve(UUID tenantId, Collection<String> allPermissions, Collection<String> teamPermissions) {
        if (allPermissions.stream().anyMatch(CurrentUser::hasPermission)) {
            return new VisibleEmployees(true, Set.of());
        }
        UUID me = CurrentUser.getEmployeeIdOrNull();
        if (me == null) {
            return new VisibleEmployees(false, Set.of());
        }
        Set<UUID> ids = new HashSet<>();
        ids.add(me);
        if (teamPermissions.stream().anyMatch(CurrentUser::hasPermission)) {
            employeeRepository.findAllByTenantIdAndReportingManagerId(tenantId, me).stream().map(Employee::getId).forEach(ids::add);
        }
        return new VisibleEmployees(false, Set.copyOf(ids));
    }

    public boolean hasTeamScope(Collection<String> teamPermissions) {
        return teamPermissions.stream().anyMatch(CurrentUser::hasPermission);
    }
}
