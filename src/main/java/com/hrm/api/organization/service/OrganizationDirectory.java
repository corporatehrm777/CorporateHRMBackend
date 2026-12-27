package com.hrm.api.organization.service;

import com.hrm.api.organization.domain.Branch;
import com.hrm.api.organization.domain.Department;
import com.hrm.api.organization.domain.Designation;
import com.hrm.api.organization.domain.State;
import com.hrm.api.organization.dto.OrganizationDtos.BranchSummary;
import com.hrm.api.organization.repository.BranchRepository;
import com.hrm.api.organization.repository.DepartmentRepository;
import com.hrm.api.organization.repository.DesignationRepository;
import com.hrm.api.organization.repository.StateRepository;
import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.tenants.service.TenantUsageProvider;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only public API of the organization module: tenant-safe existence checks and id-to-name
 * lookups that every other feature previously rebuilt from repositories.
 */
@Service
public class OrganizationDirectory implements TenantUsageProvider {

    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final StateRepository stateRepository;

    public OrganizationDirectory(
        BranchRepository branchRepository,
        DepartmentRepository departmentRepository,
        DesignationRepository designationRepository,
        StateRepository stateRepository
    ) {
        this.branchRepository = branchRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.stateRepository = stateRepository;
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> branchNames(UUID tenantId) {
        return branchRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(Branch::getId, Branch::getName));
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> departmentNames(UUID tenantId) {
        return departmentRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(Department::getId, Department::getName));
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> designationTitles(UUID tenantId) {
        return designationRepository.findAllByTenantIdOrderByLevelAscTitleAsc(tenantId).stream()
            .collect(Collectors.toMap(Designation::getId, Designation::getTitle));
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> stateNames(UUID tenantId) {
        return stateRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(State::getId, State::getName));
    }

    @Transactional(readOnly = true)
    public List<BranchSummary> branches(UUID tenantId) {
        return branchRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream().map(OrganizationDirectory::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public Optional<BranchSummary> findBranch(UUID tenantId, UUID branchId) {
        return branchId == null ? Optional.empty() : branchRepository.findByIdAndTenantId(branchId, tenantId).map(OrganizationDirectory::toSummary);
    }

    @Transactional(readOnly = true)
    public boolean branchExists(UUID tenantId, UUID branchId) {
        return branchId != null && branchRepository.existsByIdAndTenantId(branchId, tenantId);
    }

    @Transactional(readOnly = true)
    public boolean departmentExists(UUID tenantId, UUID departmentId) {
        return departmentId != null && departmentRepository.existsByIdAndTenantId(departmentId, tenantId);
    }

    @Transactional(readOnly = true)
    public boolean designationExists(UUID tenantId, UUID designationId) {
        return designationId != null && designationRepository.existsByIdAndTenantId(designationId, tenantId);
    }

    @Transactional(readOnly = true)
    public boolean stateExists(UUID tenantId, UUID stateId) {
        return stateId != null && stateRepository.existsByIdAndTenantId(stateId, tenantId);
    }

    @Override
    public String metric() {
        return TenantUsageProvider.BRANCHES;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Long> countByTenant(Collection<UUID> tenantIds) {
        return IdCount.toMap(branchRepository.countByTenantIds(tenantIds));
    }

    private static BranchSummary toSummary(Branch b) {
        return new BranchSummary(b.getId(), b.getBranchCode(), b.getName(), b.getStateId(), b.isActive());
    }
}
