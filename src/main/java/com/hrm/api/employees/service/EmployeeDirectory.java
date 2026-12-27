package com.hrm.api.employees.service;

import com.hrm.api.employees.domain.Employee;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.repository.EmployeeProfileRow;
import com.hrm.api.employees.repository.EmployeeRepository;
import com.hrm.api.organization.service.WorkforcePort;
import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.tenants.service.TenantUsageProvider;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only public API of the employees module. Other features use these views instead of the
 * employee repositories; it also implements the organization and tenants ports.
 */
@Service
public class EmployeeDirectory implements WorkforcePort, TenantUsageProvider {

    private final EmployeeRepository employeeRepository;

    public EmployeeDirectory(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public Optional<EmployeeSummary> find(UUID tenantId, UUID employeeId) {
        return employeeId == null ? Optional.empty() : employeeRepository.findByIdAndTenantId(employeeId, tenantId).map(EmployeeDirectory::toSummary);
    }

    @Transactional(readOnly = true)
    public List<EmployeeSummary> findAll(UUID tenantId, Collection<UUID> employeeIds) {
        return employeeIds.isEmpty() ? List.of()
            : employeeRepository.findAllByTenantIdAndIdIn(tenantId, employeeIds).stream().map(EmployeeDirectory::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeSummary> listAll(UUID tenantId) {
        return employeeRepository.findAllByTenantIdOrderByFullNameAsc(tenantId).stream().map(EmployeeDirectory::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> names(UUID tenantId, Collection<UUID> employeeIds) {
        return findAll(tenantId, employeeIds).stream().collect(Collectors.toMap(EmployeeSummary::id, EmployeeSummary::fullName));
    }

    /** Batch lookup keyed by upper-cased biometric code (one query per ingestion batch). */
    @Transactional(readOnly = true)
    public Map<String, EmployeeSummary> byBiometricCodes(UUID tenantId, Collection<String> codes) {
        if (codes.isEmpty()) {
            return Map.of();
        }
        return employeeRepository.findAllByTenantIdAndBiometricEmployeeCodeIn(tenantId, codes).stream()
            .filter(e -> e.getBiometricEmployeeCode() != null)
            .collect(Collectors.toMap(e -> e.getBiometricEmployeeCode().toUpperCase(Locale.ROOT), EmployeeDirectory::toSummary, (a, b) -> a));
    }

    @Transactional(readOnly = true)
    public boolean isDirectReport(UUID tenantId, UUID managerEmployeeId, UUID employeeId) {
        return managerEmployeeId != null && employeeId != null
            && employeeRepository.existsByIdAndTenantIdAndReportingManagerId(employeeId, tenantId, managerEmployeeId);
    }

    @Transactional(readOnly = true)
    public List<EmployeeProfileView> profiles(UUID tenantId, UUID branchId, UUID departmentId) {
        return employeeRepository.findProfiles(tenantId, branchId, departmentId).stream().map(EmployeeDirectory::toProfile).toList();
    }

    @Transactional(readOnly = true)
    public Optional<EmployeeProfileView> findProfile(UUID tenantId, UUID employeeId) {
        return employeeId == null ? Optional.empty() : employeeRepository.findProfile(tenantId, employeeId).map(EmployeeDirectory::toProfile);
    }

    // ---- WorkforcePort (organization) -------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Long> headcountByBranch(UUID tenantId) {
        return IdCount.toMap(employeeRepository.countByBranch(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Long> headcountByDepartment(UUID tenantId) {
        return IdCount.toMap(employeeRepository.countByDepartment(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Long> headcountByDesignation(UUID tenantId) {
        return IdCount.toMap(employeeRepository.countByDesignation(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean employeeExists(UUID tenantId, UUID employeeId) {
        return employeeId != null && employeeRepository.existsByIdAndTenantId(employeeId, tenantId);
    }

    // ---- TenantUsageProvider (tenants) ------------------------------------------------------

    @Override
    public String metric() {
        return TenantUsageProvider.ACTIVE_EMPLOYEES;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Long> countByTenant(Collection<UUID> tenantIds) {
        return IdCount.toMap(employeeRepository.countByTenantIds(tenantIds));
    }

    static EmployeeSummary toSummary(Employee e) {
        return new EmployeeSummary(e.getId(), e.getEmployeeCode(), e.getFullName(), e.getWorkEmail(), e.getBiometricEmployeeCode(),
            e.getBranchId(), e.getDepartmentId(), e.getDesignationId(), e.getReportingManagerId(), e.isAttendanceProcessingEnabled());
    }

    private static EmployeeProfileView toProfile(EmployeeProfileRow r) {
        return new EmployeeProfileView(r.id(), r.employeeCode(), r.fullName(), r.workEmail(), r.branchId(), r.departmentId(),
            r.designationId(), r.reportingManagerId(), r.dateOfBirth(),
            r.showBirthdayToPeers() == null || r.showBirthdayToPeers(),
            r.showAnniversaryToPeers() == null || r.showAnniversaryToPeers(),
            r.joiningDate(), r.exitDate(),
            r.employmentType() != null ? r.employmentType() : EmployeeEnums.EmploymentType.FullTime,
            r.employmentStatus() != null ? r.employmentStatus() : EmployeeEnums.EmploymentStatus.Active,
            r.probationStatus() != null ? r.probationStatus() : EmployeeEnums.ProbationStatus.Confirmed);
    }

    static <T> Map<UUID, T> index(Collection<T> items, Function<T, UUID> key) {
        return items.stream().collect(Collectors.toMap(key, Function.identity(), (a, b) -> a));
    }
}
