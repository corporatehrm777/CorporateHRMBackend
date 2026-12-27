package com.hrm.api.shifts.service;

import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.dto.OrganizationDtos.BranchSummary;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shifts.domain.BranchShiftAssignment;
import com.hrm.api.shifts.domain.CompanyDefaultShift;
import com.hrm.api.shifts.domain.DepartmentShiftAssignment;
import com.hrm.api.shifts.domain.EmployeeShiftAssignment;
import com.hrm.api.shifts.domain.Shift;
import com.hrm.api.shifts.domain.ShiftAssignmentBase;
import com.hrm.api.shifts.domain.ShiftAssignmentHistory;
import com.hrm.api.shifts.domain.ShiftEnums.ShiftAssignmentLevel;
import com.hrm.api.shifts.domain.ShiftRotation;
import com.hrm.api.shifts.dto.ShiftDtos.CreateShiftAssignmentRequest;
import com.hrm.api.shifts.dto.ShiftDtos.EndShiftAssignmentRequest;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftAssignmentDto;
import com.hrm.api.shifts.event.ShiftScheduleChangedEvent;
import com.hrm.api.shifts.repository.BranchShiftAssignmentRepository;
import com.hrm.api.shifts.repository.CompanyDefaultShiftRepository;
import com.hrm.api.shifts.repository.DepartmentShiftAssignmentRepository;
import com.hrm.api.shifts.repository.EmployeeShiftAssignmentRepository;
import com.hrm.api.shifts.repository.ShiftAssignmentHistoryRepository;
import com.hrm.api.shifts.repository.ShiftAssignmentRepository;
import com.hrm.api.shifts.repository.ShiftPolicyRepository;
import com.hrm.api.shifts.repository.ShiftRepository;
import com.hrm.api.shifts.repository.ShiftRotationRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Company, branch, department and employee shift assignments (SHF-008..011, 014..017). The four
 * levels share one code path through {@link LevelStore}; they differ only in repository, target
 * lookup and naming.
 */
@Service
public class ShiftAssignmentService {

    /** Per-level persistence: repository, factory and "active assignments of this target". */
    private record LevelStore<A extends ShiftAssignmentBase>(
        ShiftAssignmentRepository<A> repository,
        Supplier<A> factory,
        BiFunction<UUID, UUID, List<A>> activeForTarget
    ) {}

    private final Map<ShiftAssignmentLevel, LevelStore<? extends ShiftAssignmentBase>> stores = new EnumMap<>(ShiftAssignmentLevel.class);
    private final ShiftRepository shiftRepository;
    private final ShiftPolicyRepository policyRepository;
    private final ShiftRotationRepository rotationRepository;
    private final ShiftAssignmentHistoryRepository historyRepository;
    private final OrganizationDirectory organization;
    private final EmployeeDirectory employees;
    private final AuditService auditService;
    private final ApplicationEventPublisher events;

    public ShiftAssignmentService(
        CompanyDefaultShiftRepository companyRepository,
        BranchShiftAssignmentRepository branchRepository,
        DepartmentShiftAssignmentRepository departmentRepository,
        EmployeeShiftAssignmentRepository employeeRepository,
        ShiftRepository shiftRepository,
        ShiftPolicyRepository policyRepository,
        ShiftRotationRepository rotationRepository,
        ShiftAssignmentHistoryRepository historyRepository,
        OrganizationDirectory organization,
        EmployeeDirectory employees,
        AuditService auditService,
        ApplicationEventPublisher events
    ) {
        stores.put(ShiftAssignmentLevel.Company, new LevelStore<>(companyRepository, CompanyDefaultShift::new,
            (tenantId, target) -> companyRepository.findAllByTenantIdAndIsActiveTrue(tenantId)));
        stores.put(ShiftAssignmentLevel.Branch, new LevelStore<>(branchRepository, BranchShiftAssignment::new,
            branchRepository::findAllByTenantIdAndBranchIdAndIsActiveTrue));
        stores.put(ShiftAssignmentLevel.Department, new LevelStore<>(departmentRepository, DepartmentShiftAssignment::new,
            departmentRepository::findAllByTenantIdAndDepartmentIdAndIsActiveTrue));
        stores.put(ShiftAssignmentLevel.Employee, new LevelStore<>(employeeRepository, EmployeeShiftAssignment::new,
            employeeRepository::findAllByTenantIdAndEmployeeIdAndIsActiveTrue));
        this.shiftRepository = shiftRepository;
        this.policyRepository = policyRepository;
        this.rotationRepository = rotationRepository;
        this.historyRepository = historyRepository;
        this.organization = organization;
        this.employees = employees;
        this.auditService = auditService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<ShiftAssignmentDto> getAssignments() {
        UUID tenantId = TenantContext.requireTenantId();
        Names names = names(tenantId);
        List<ShiftAssignmentDto> out = new ArrayList<>();
        for (ShiftAssignmentLevel level : ShiftAssignmentLevel.values()) {
            for (ShiftAssignmentBase a : stores.get(level).repository().findAllByTenantIdOrderByEffectiveFromDesc(tenantId)) {
                out.add(toDto(level, a, names));
            }
        }
        return out;
    }

    @Transactional
    public Result<ShiftAssignmentDto> createAssignment(CreateShiftAssignmentRequest req) {
        return create(stores.get(req.level()), req);
    }

    private <A extends ShiftAssignmentBase> Result<ShiftAssignmentDto> create(LevelStore<A> store, CreateShiftAssignmentRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (req.effectiveTo() != null && req.effectiveTo().isBefore(req.effectiveFrom())) {
            return Result.failure(DomainError.validation("SHF-015", "EffectiveTo cannot precede EffectiveFrom."));
        }
        if ((req.shiftId() == null) == (req.rotationId() == null)) {
            return Result.failure(DomainError.validation("SHF-024", "Choose either a shift or a rotation for the assignment."));
        }
        if (req.shiftId() != null && shiftRepository.findByIdAndTenantId(req.shiftId(), tenantId).filter(Shift::isActive).isEmpty()) {
            return Result.failure(DomainError.notFound("SHF-003", "Active shift not found."));
        }
        if (req.rotationId() != null && rotationRepository.findByIdAndTenantId(req.rotationId(), tenantId).filter(ShiftRotation::isActive).isEmpty()) {
            return Result.failure(DomainError.notFound("SHF-025", "Active rotation not found."));
        }
        if (req.shiftPolicyId() != null && !policyRepository.existsByIdAndTenantId(req.shiftPolicyId(), tenantId)) {
            return Result.failure(DomainError.notFound("SHF-017", "Shift policy not found."));
        }
        Result<String> target = resolveTarget(tenantId, req.level(), req.targetEntityId());
        if (target.isFailure()) {
            return target.propagateFailure();
        }
        boolean overlaps = store.activeForTarget().apply(tenantId, req.targetEntityId()).stream()
            .anyMatch(a -> datesOverlap(a.getEffectiveFrom(), a.getEffectiveTo(), req.effectiveFrom(), req.effectiveTo()));
        if (overlaps) {
            return Result.failure(DomainError.conflict("SHF-016",
                "An active " + req.level() + " assignment already covers part of this period; end it first."));
        }
        A a = store.factory().get();
        a.setTenantId(tenantId);
        a.setTargetId(req.level() == ShiftAssignmentLevel.Company ? null : req.targetEntityId());
        a.setShiftId(req.shiftId());
        a.setRotationId(req.rotationId());
        a.setShiftPolicyId(req.shiftPolicyId());
        a.setEffectiveFrom(req.effectiveFrom());
        a.setEffectiveTo(req.effectiveTo());
        store.repository().save(a);
        recordHistory(tenantId, req.level(), a, "Assigned");
        ShiftAssignmentDto dto = toDto(req.level(), a, names(tenantId));
        auditService.record(tenantId, "ShiftAssignment", a.getId(), "Assign", null, dto);
        events.publishEvent(new ShiftScheduleChangedEvent(tenantId, req.level(), a.getTargetId(), a.getEffectiveFrom(), a.getEffectiveTo()));
        return Result.success(dto);
    }

    /** Ends an assignment (SHF-017); the change is kept in assignment history (SHF-014). */
    @Transactional
    public Result<ShiftAssignmentDto> endAssignment(ShiftAssignmentLevel level, UUID id, EndShiftAssignmentRequest req) {
        return end(stores.get(level), level, id, req);
    }

    private <A extends ShiftAssignmentBase> Result<ShiftAssignmentDto> end(
        LevelStore<A> store, ShiftAssignmentLevel level, UUID id, EndShiftAssignmentRequest req
    ) {
        UUID tenantId = TenantContext.requireTenantId();
        Optional<A> found = store.repository().findByIdAndTenantId(id, tenantId);
        if (found.isEmpty() || !found.get().isActive()) {
            return Result.failure(DomainError.notFound("SHF-026", "Active shift assignment not found."));
        }
        A a = found.get();
        if (req.effectiveTo().isBefore(a.getEffectiveFrom().minusDays(1))) {
            return Result.failure(DomainError.validation("SHF-015", "EffectiveTo cannot precede EffectiveFrom."));
        }
        ShiftAssignmentDto before = toDto(level, a, names(tenantId));
        LocalDate previousEnd = a.getEffectiveTo();
        if (req.effectiveTo().isBefore(a.getEffectiveFrom())) {
            a.setActive(false); // ended before it started: cancelled
        } else {
            a.setEffectiveTo(req.effectiveTo());
        }
        recordHistory(tenantId, level, a, a.isActive() ? "Ended" : "Cancelled");
        ShiftAssignmentDto after = toDto(level, a, names(tenantId));
        auditService.record(tenantId, "ShiftAssignment", id, "End",
            before, Map.of("assignment", after, "reason", req.reason() == null ? "" : req.reason().trim()));
        LocalDate affectedFrom = req.effectiveTo().plusDays(1);
        events.publishEvent(new ShiftScheduleChangedEvent(tenantId, level, a.getTargetId(), affectedFrom, previousEnd));
        return Result.success(after);
    }

    private void recordHistory(UUID tenantId, ShiftAssignmentLevel level, ShiftAssignmentBase a, String action) {
        ShiftAssignmentHistory hist = new ShiftAssignmentHistory();
        hist.setTenantId(tenantId);
        hist.setAssignmentLevel(level);
        hist.setTargetEntityId(a.getTargetId());
        hist.setEmployeeId(level == ShiftAssignmentLevel.Employee ? a.getTargetId() : null);
        hist.setShiftId(a.getShiftId());
        hist.setRotationId(a.getRotationId());
        hist.setEffectiveFrom(a.getEffectiveFrom());
        hist.setEffectiveTo(a.getEffectiveTo());
        hist.setAction(action);
        historyRepository.save(hist);
    }

    private Result<String> resolveTarget(UUID tenantId, ShiftAssignmentLevel level, UUID targetId) {
        return switch (level) {
            case Company -> Result.success("Company Default");
            case Branch -> organization.findBranch(tenantId, targetId).map(BranchSummary::name).map(Result::success)
                .orElseGet(() -> Result.failure(DomainError.notFound("SHF-004", "Target branch not found.")));
            case Department -> Optional.ofNullable(targetId == null ? null : organization.departmentNames(tenantId).get(targetId))
                .map(Result::success)
                .orElseGet(() -> Result.failure(DomainError.notFound("SHF-005", "Target department not found.")));
            case Employee -> employees.find(tenantId, targetId).map(EmployeeSummary::fullName).map(Result::success)
                .orElseGet(() -> Result.failure(DomainError.notFound("SHF-006", "Target employee not found.")));
        };
    }

    private record Names(Map<UUID, Shift> shifts, Map<UUID, String> rotations, Map<UUID, String> branches,
                         Map<UUID, String> departments, Function<UUID, String> employee) {}

    private Names names(UUID tenantId) {
        Map<UUID, Shift> shifts = shiftRepository.findAllByTenantIdOrderByStartTimeAsc(tenantId).stream()
            .collect(Collectors.toMap(Shift::getId, s -> s));
        Map<UUID, String> rotations = rotationRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(ShiftRotation::getId, ShiftRotation::getName));
        List<UUID> employeeIds = stores.get(ShiftAssignmentLevel.Employee).repository()
            .findAllByTenantIdOrderByEffectiveFromDesc(tenantId).stream().map(ShiftAssignmentBase::getTargetId).distinct().toList();
        Map<UUID, String> employeeNames = employees.names(tenantId, employeeIds);
        return new Names(shifts, rotations, organization.branchNames(tenantId), organization.departmentNames(tenantId),
            id -> employeeNames.getOrDefault(id, ""));
    }

    private static ShiftAssignmentDto toDto(ShiftAssignmentLevel level, ShiftAssignmentBase a, Names names) {
        Shift s = a.getShiftId() != null ? names.shifts().get(a.getShiftId()) : null;
        String targetName = switch (level) {
            case Company -> "Company Default";
            case Branch -> names.branches().getOrDefault(a.getTargetId(), "");
            case Department -> names.departments().getOrDefault(a.getTargetId(), "");
            case Employee -> names.employee().apply(a.getTargetId());
        };
        return new ShiftAssignmentDto(a.getId(), level, a.getTargetId(), targetName,
            a.getShiftId(), s != null ? s.getCode() : null, s != null ? s.getName() : null,
            a.getRotationId(), a.getRotationId() != null ? names.rotations().get(a.getRotationId()) : null,
            a.getShiftPolicyId(), a.getEffectiveFrom(), a.getEffectiveTo(), a.isActive());
    }

    static boolean datesOverlap(LocalDate aFrom, LocalDate aTo, LocalDate bFrom, LocalDate bTo) {
        LocalDate endA = aTo != null ? aTo : LocalDate.MAX;
        LocalDate endB = bTo != null ? bTo : LocalDate.MAX;
        return !aFrom.isAfter(endB) && !bFrom.isAfter(endA);
    }

    /** True when any active assignment at any level points at the rotation. */
    boolean isRotationInUse(UUID tenantId, UUID rotationId) {
        return stores.values().stream().anyMatch(s -> s.repository().existsByTenantIdAndRotationIdAndIsActiveTrue(tenantId, rotationId));
    }
}
