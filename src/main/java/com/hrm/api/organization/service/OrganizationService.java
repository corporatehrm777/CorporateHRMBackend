package com.hrm.api.organization.service;

import com.hrm.api.organization.domain.Branch;
import com.hrm.api.organization.domain.Department;
import com.hrm.api.organization.domain.Designation;
import com.hrm.api.organization.domain.OrganizationHierarchyNode;
import com.hrm.api.organization.domain.State;
import com.hrm.api.organization.dto.OrganizationDtos.BranchDto;
import com.hrm.api.organization.dto.OrganizationDtos.CreateOrgHierarchyNodeRequest;
import com.hrm.api.organization.dto.OrganizationDtos.CreateStateRequest;
import com.hrm.api.organization.dto.OrganizationDtos.DepartmentDto;
import com.hrm.api.organization.dto.OrganizationDtos.DesignationDto;
import com.hrm.api.organization.dto.OrganizationDtos.OrgHierarchyNodeDto;
import com.hrm.api.organization.dto.OrganizationDtos.SaveBranchRequest;
import com.hrm.api.organization.dto.OrganizationDtos.SaveDepartmentRequest;
import com.hrm.api.organization.dto.OrganizationDtos.SaveDesignationRequest;
import com.hrm.api.organization.dto.OrganizationDtos.StateDto;
import com.hrm.api.organization.repository.BranchRepository;
import com.hrm.api.organization.repository.DepartmentRepository;
import com.hrm.api.organization.repository.DesignationRepository;
import com.hrm.api.organization.repository.OrganizationHierarchyNodeRepository;
import com.hrm.api.organization.repository.StateRepository;
import com.hrm.api.platform.service.PlatformSettingsService;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Organization structure use cases: states, branches, departments, designations, hierarchy. */
@Service
public class OrganizationService {

    private final StateRepository stateRepository;
    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final OrganizationHierarchyNodeRepository hierarchyRepository;
    private final ObjectProvider<WorkforcePort> workforce;
    private final AuditService auditService;
    private final PlatformSettingsService platformSettings;

    public OrganizationService(
        StateRepository stateRepository,
        BranchRepository branchRepository,
        DepartmentRepository departmentRepository,
        DesignationRepository designationRepository,
        OrganizationHierarchyNodeRepository hierarchyRepository,
        ObjectProvider<WorkforcePort> workforce,
        AuditService auditService,
        PlatformSettingsService platformSettings
    ) {
        this.stateRepository = stateRepository;
        this.branchRepository = branchRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.hierarchyRepository = hierarchyRepository;
        this.workforce = workforce;
        this.auditService = auditService;
        this.platformSettings = platformSettings;
    }

    // ---- States ------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<StateDto> getStates() {
        return stateRepository.findAllByTenantIdOrderByNameAsc(TenantContext.requireTenantId()).stream()
            .map(OrganizationService::toStateDto).toList();
    }

    @Transactional
    public Result<StateDto> createState(CreateStateRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = normalizeCode(req.code());
        if (stateRepository.existsByTenantIdAndCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("ORG-001", "State code '" + code + "' already exists."));
        }
        State state = new State();
        state.setTenantId(tenantId);
        state.setCode(code);
        state.setName(req.name().trim());
        state.setCountry(req.country() != null && !req.country().isBlank() ? req.country().trim() : platformSettings.current().defaultCountry());
        stateRepository.save(state);
        auditService.record(tenantId, "State", state.getId(), "Create", null, Map.of("code", code));
        return Result.success(toStateDto(state));
    }

    @Transactional
    public Result<StateDto> updateState(UUID id, CreateStateRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        State state = stateRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (state == null) {
            return Result.failure(DomainError.notFound("ORG-012", "State not found."));
        }
        String code = normalizeCode(req.code());
        if (stateRepository.findByTenantIdAndCode(tenantId, code).filter(other -> !other.getId().equals(id)).isPresent()) {
            return Result.failure(DomainError.conflict("ORG-001", "State code '" + code + "' already exists."));
        }
        StateDto before = toStateDto(state);
        state.setCode(code);
        state.setName(req.name().trim());
        if (req.country() != null && !req.country().isBlank()) {
            state.setCountry(req.country().trim());
        }
        StateDto after = toStateDto(state);
        auditService.record(tenantId, "State", id, "Update", before, after);
        return Result.success(after);
    }

    // ---- Branches ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<BranchDto> getBranches() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, String> stateNames = stateNames(tenantId);
        Map<UUID, Long> headcount = headcount(tenantId, WorkforcePort::headcountByBranch);
        return branchRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .map(b -> toBranchDto(b, stateNames, headcount)).toList();
    }

    @Transactional
    public Result<BranchDto> createBranch(SaveBranchRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = normalizeCode(req.branchCode());
        if (branchRepository.existsByTenantIdAndBranchCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("ORG-002", "Branch code '" + code + "' already exists."));
        }
        if (!stateRepository.existsByIdAndTenantId(req.stateId(), tenantId)) {
            return Result.failure(DomainError.notFound("ORG-003", "State not found."));
        }
        Branch branch = new Branch();
        branch.setTenantId(tenantId);
        applyBranch(branch, req, code);
        branchRepository.save(branch);
        auditService.record(tenantId, "Branch", branch.getId(), "Create", null, Map.of("code", code, "name", branch.getName()));
        return Result.success(toBranchDto(branch, stateNames(tenantId), Map.of()));
    }

    @Transactional
    public Result<BranchDto> updateBranch(UUID id, SaveBranchRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Branch branch = branchRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (branch == null) {
            return Result.failure(DomainError.notFound("ORG-004", "Branch not found."));
        }
        String code = normalizeCode(req.branchCode());
        if (!code.equals(branch.getBranchCode()) && branchRepository.existsByTenantIdAndBranchCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("ORG-002", "Branch code '" + code + "' already exists."));
        }
        if (!stateRepository.existsByIdAndTenantId(req.stateId(), tenantId)) {
            return Result.failure(DomainError.notFound("ORG-003", "State not found."));
        }
        applyBranch(branch, req, code);
        auditService.record(tenantId, "Branch", id, "Update", null, Map.of("code", code, "name", branch.getName()));
        return Result.success(toBranchDto(branch, stateNames(tenantId), headcount(tenantId, WorkforcePort::headcountByBranch)));
    }

    @Transactional
    public Result<BranchDto> setBranchActivation(UUID id, boolean isActive) {
        UUID tenantId = TenantContext.requireTenantId();
        Branch branch = branchRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (branch == null) {
            return Result.failure(DomainError.notFound("ORG-004", "Branch not found."));
        }
        branch.setActive(isActive);
        auditService.record(tenantId, "Branch", id, isActive ? "Activate" : "Deactivate", null, isActive);
        return Result.success(toBranchDto(branch, stateNames(tenantId), headcount(tenantId, WorkforcePort::headcountByBranch)));
    }

    // ---- Departments & designations ----------------------------------------------------------

    @Transactional(readOnly = true)
    public List<DepartmentDto> getDepartments() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, Long> headcount = headcount(tenantId, WorkforcePort::headcountByDepartment);
        return departmentRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .map(d -> toDepartmentDto(d, headcount.getOrDefault(d.getId(), 0L))).toList();
    }

    @Transactional
    public Result<DepartmentDto> createDepartment(SaveDepartmentRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = normalizeCode(req.code());
        if (departmentRepository.existsByTenantIdAndCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("ORG-005", "Department code '" + code + "' already exists."));
        }
        if (req.parentDepartmentId() != null && !departmentRepository.existsByIdAndTenantId(req.parentDepartmentId(), tenantId)) {
            return Result.failure(DomainError.validation("ORG-008", "Parent department not found."));
        }
        if (req.headEmployeeId() != null && !employeeExists(tenantId, req.headEmployeeId())) {
            return Result.failure(DomainError.validation("ORG-009", "Head of department must be an employee of this organization."));
        }
        Department d = new Department();
        d.setTenantId(tenantId);
        d.setCode(code);
        d.setName(req.name().trim());
        d.setDescription(req.description() != null ? req.description().trim() : "");
        d.setParentDepartmentId(req.parentDepartmentId());
        d.setHeadEmployeeId(req.headEmployeeId());
        d.setActive(req.isActive());
        departmentRepository.save(d);
        auditService.record(tenantId, "Department", d.getId(), "Create", null, Map.of("code", code, "name", d.getName()));
        return Result.success(toDepartmentDto(d, 0));
    }

    @Transactional(readOnly = true)
    public List<DesignationDto> getDesignations() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, Long> headcount = headcount(tenantId, WorkforcePort::headcountByDesignation);
        return designationRepository.findAllByTenantIdOrderByLevelAscTitleAsc(tenantId).stream()
            .map(d -> toDesignationDto(d, headcount.getOrDefault(d.getId(), 0L))).toList();
    }

    @Transactional
    public Result<DesignationDto> createDesignation(SaveDesignationRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = normalizeCode(req.code());
        if (designationRepository.existsByTenantIdAndCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("ORG-006", "Designation code '" + code + "' already exists."));
        }
        Designation d = new Designation();
        d.setTenantId(tenantId);
        d.setCode(code);
        d.setTitle(req.title().trim());
        d.setLevel(req.level());
        d.setDescription(req.description() != null ? req.description().trim() : "");
        d.setActive(req.isActive());
        designationRepository.save(d);
        auditService.record(tenantId, "Designation", d.getId(), "Create", null, Map.of("code", code, "title", d.getTitle()));
        return Result.success(toDesignationDto(d, 0));
    }

    @Transactional
    public Result<DepartmentDto> updateDepartment(UUID id, SaveDepartmentRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Department d = departmentRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (d == null) {
            return Result.failure(DomainError.notFound("ORG-013", "Department not found."));
        }
        String code = normalizeCode(req.code());
        if (departmentRepository.findByTenantIdAndCode(tenantId, code).filter(other -> !other.getId().equals(id)).isPresent()) {
            return Result.failure(DomainError.conflict("ORG-005", "Department code '" + code + "' already exists."));
        }
        if (req.parentDepartmentId() != null && createsCycle(tenantId, id, req.parentDepartmentId())) {
            return Result.failure(DomainError.validation("ORG-014", "A department cannot be its own parent or the parent of its ancestor."));
        }
        if (req.headEmployeeId() != null && !employeeExists(tenantId, req.headEmployeeId())) {
            return Result.failure(DomainError.validation("ORG-009", "Head of department must be an employee of this organization."));
        }
        DepartmentDto before = toDepartmentDto(d, 0);
        d.setCode(code);
        d.setName(req.name().trim());
        d.setDescription(req.description() != null ? req.description().trim() : "");
        d.setParentDepartmentId(req.parentDepartmentId());
        d.setHeadEmployeeId(req.headEmployeeId());
        d.setActive(req.isActive());
        DepartmentDto after = toDepartmentDto(d, headcount(tenantId, WorkforcePort::headcountByDepartment).getOrDefault(id, 0L));
        auditService.record(tenantId, "Department", id, "Update", before, after);
        return Result.success(after);
    }

    @Transactional
    public Result<DepartmentDto> setDepartmentActivation(UUID id, boolean isActive) {
        UUID tenantId = TenantContext.requireTenantId();
        Department d = departmentRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (d == null) {
            return Result.failure(DomainError.notFound("ORG-013", "Department not found."));
        }
        d.setActive(isActive);
        auditService.record(tenantId, "Department", id, isActive ? "Activate" : "Deactivate", null, isActive);
        return Result.success(toDepartmentDto(d, headcount(tenantId, WorkforcePort::headcountByDepartment).getOrDefault(id, 0L)));
    }

    @Transactional
    public Result<DesignationDto> updateDesignation(UUID id, SaveDesignationRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Designation d = designationRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (d == null) {
            return Result.failure(DomainError.notFound("ORG-015", "Designation not found."));
        }
        String code = normalizeCode(req.code());
        if (designationRepository.findByTenantIdAndCode(tenantId, code).filter(other -> !other.getId().equals(id)).isPresent()) {
            return Result.failure(DomainError.conflict("ORG-006", "Designation code '" + code + "' already exists."));
        }
        DesignationDto before = toDesignationDto(d, 0);
        d.setCode(code);
        d.setTitle(req.title().trim());
        d.setLevel(req.level());
        d.setDescription(req.description() != null ? req.description().trim() : "");
        d.setActive(req.isActive());
        DesignationDto after = toDesignationDto(d, headcount(tenantId, WorkforcePort::headcountByDesignation).getOrDefault(id, 0L));
        auditService.record(tenantId, "Designation", id, "Update", before, after);
        return Result.success(after);
    }

    @Transactional
    public Result<DesignationDto> setDesignationActivation(UUID id, boolean isActive) {
        UUID tenantId = TenantContext.requireTenantId();
        Designation d = designationRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (d == null) {
            return Result.failure(DomainError.notFound("ORG-015", "Designation not found."));
        }
        d.setActive(isActive);
        auditService.record(tenantId, "Designation", id, isActive ? "Activate" : "Deactivate", null, isActive);
        return Result.success(toDesignationDto(d, headcount(tenantId, WorkforcePort::headcountByDesignation).getOrDefault(id, 0L)));
    }

    /** True when making {@code parentId} the parent of {@code departmentId} would create a loop. */
    private boolean createsCycle(UUID tenantId, UUID departmentId, UUID parentId) {
        Map<UUID, UUID> parents = departmentRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .filter(dep -> dep.getParentDepartmentId() != null)
            .collect(Collectors.toMap(Department::getId, Department::getParentDepartmentId));
        if (!departmentRepository.existsByIdAndTenantId(parentId, tenantId)) {
            return true;
        }
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        for (UUID current = parentId; current != null && seen.add(current); current = parents.get(current)) {
            if (current.equals(departmentId)) {
                return true;
            }
        }
        return false;
    }

    // ---- Hierarchy ---------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<OrgHierarchyNodeDto> getHierarchy() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, String> branchNames = branchRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(Branch::getId, Branch::getName));
        Map<UUID, String> deptNames = departmentRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(Department::getId, Department::getName));
        return hierarchyRepository.findAllByTenantId(tenantId).stream()
            .map(n -> toNodeDto(n, branchNames.getOrDefault(n.getBranchId(), ""), deptNames.getOrDefault(n.getDepartmentId(), "")))
            .toList();
    }

    @Transactional
    public Result<OrgHierarchyNodeDto> createHierarchyNode(CreateOrgHierarchyNodeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Branch branch = branchRepository.findByIdAndTenantId(req.branchId(), tenantId).orElse(null);
        Department dept = departmentRepository.findByIdAndTenantId(req.departmentId(), tenantId).orElse(null);
        if (branch == null || dept == null) {
            return Result.failure(DomainError.notFound("ORG-007", "Branch or department not found."));
        }
        if (req.parentNodeId() != null && !hierarchyRepository.existsByIdAndTenantId(req.parentNodeId(), tenantId)) {
            return Result.failure(DomainError.validation("ORG-010", "Parent hierarchy node not found."));
        }
        if (req.managerEmployeeId() != null && !employeeExists(tenantId, req.managerEmployeeId())) {
            return Result.failure(DomainError.validation("ORG-011", "Manager must be an employee of this organization."));
        }
        OrganizationHierarchyNode node = new OrganizationHierarchyNode();
        node.setTenantId(tenantId);
        node.setBranchId(branch.getId());
        node.setDepartmentId(dept.getId());
        node.setParentNodeId(req.parentNodeId());
        node.setManagerEmployeeId(req.managerEmployeeId());
        node.setEffectiveFrom(req.effectiveFrom());
        hierarchyRepository.save(node);
        auditService.record(tenantId, "OrganizationHierarchyNode", node.getId(), "Create", null,
            Map.of("branch", branch.getName(), "department", dept.getName()));
        return Result.success(toNodeDto(node, branch.getName(), dept.getName()));
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private Map<UUID, String> stateNames(UUID tenantId) {
        return stateRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream().collect(Collectors.toMap(State::getId, State::getName));
    }

    private Map<UUID, Long> headcount(UUID tenantId, java.util.function.BiFunction<WorkforcePort, UUID, Map<UUID, Long>> query) {
        WorkforcePort port = workforce.getIfAvailable();
        return port == null ? Map.of() : query.apply(port, tenantId);
    }

    private boolean employeeExists(UUID tenantId, UUID employeeId) {
        WorkforcePort port = workforce.getIfAvailable();
        return port != null && port.employeeExists(tenantId, employeeId);
    }

    private static void applyBranch(Branch b, SaveBranchRequest req, String code) {
        b.setBranchCode(code);
        b.setName(req.name().trim());
        b.setAddress(req.address() != null ? req.address().trim() : "");
        b.setCity(req.city().trim());
        b.setStateId(req.stateId());
        b.setPostalCode(req.postalCode() != null ? req.postalCode().trim() : "");
        b.setPhone(req.phone() != null ? req.phone().trim() : "");
        b.setHeadquarters(req.isHeadquarters());
        b.setActive(req.isActive());
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static StateDto toStateDto(State s) {
        return new StateDto(s.getId(), s.getCode(), s.getName(), s.getCountry());
    }

    private static BranchDto toBranchDto(Branch b, Map<UUID, String> stateNames, Map<UUID, Long> headcount) {
        return new BranchDto(b.getId(), b.getBranchCode(), b.getName(), b.getAddress(), b.getCity(), b.getStateId(),
            stateNames.getOrDefault(b.getStateId(), ""), b.getPostalCode(), b.getPhone(), b.isHeadquarters(), b.isActive(),
            headcount.getOrDefault(b.getId(), 0L));
    }

    private static DepartmentDto toDepartmentDto(Department d, long employees) {
        return new DepartmentDto(d.getId(), d.getCode(), d.getName(), d.getDescription(), d.getParentDepartmentId(),
            d.getHeadEmployeeId(), d.isActive(), employees);
    }

    private static DesignationDto toDesignationDto(Designation d, long employees) {
        return new DesignationDto(d.getId(), d.getCode(), d.getTitle(), d.getLevel(), d.getDescription(), d.isActive(), employees);
    }

    private static OrgHierarchyNodeDto toNodeDto(OrganizationHierarchyNode n, String branchName, String departmentName) {
        return new OrgHierarchyNodeDto(n.getId(), n.getBranchId(), branchName, n.getDepartmentId(), departmentName,
            n.getParentNodeId(), n.getManagerEmployeeId(), n.getEffectiveFrom(), n.getEffectiveTo());
    }
}
