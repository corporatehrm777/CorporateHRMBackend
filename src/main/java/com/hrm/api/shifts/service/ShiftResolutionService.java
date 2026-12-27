package com.hrm.api.shifts.service;

import com.hrm.api.shifts.domain.BranchShiftAssignment;
import com.hrm.api.shifts.domain.CompanyDefaultShift;
import com.hrm.api.shifts.domain.DepartmentShiftAssignment;
import com.hrm.api.shifts.domain.EmployeeShiftAssignment;
import com.hrm.api.shifts.domain.Shift;
import com.hrm.api.shifts.domain.ShiftAssignmentRule;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.domain.ShiftPolicy;
import com.hrm.api.shifts.domain.ShiftRotation;
import com.hrm.api.shifts.domain.ShiftRotationSlot;
import com.hrm.api.shifts.domain.WeeklyOffConfiguration;
import com.hrm.api.shifts.dto.ShiftDtos.ResolvedShiftResult;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftSubject;
import com.hrm.api.shifts.repository.BranchShiftAssignmentRepository;
import com.hrm.api.shifts.repository.CompanyDefaultShiftRepository;
import com.hrm.api.shifts.repository.DepartmentShiftAssignmentRepository;
import com.hrm.api.shifts.repository.EmployeeShiftAssignmentRepository;
import com.hrm.api.shifts.repository.ShiftPolicyRepository;
import com.hrm.api.shifts.repository.ShiftRepository;
import com.hrm.api.shifts.repository.ShiftRotationRepository;
import com.hrm.api.shifts.repository.ShiftRotationSlotRepository;
import com.hrm.api.shifts.repository.WeeklyOffConfigurationRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolves the effective shift with strict precedence Employee > Department > Branch > Company
 * (BR-006). The precedence is an ordered chain of identical rules (one generic matcher). An
 * assignment can point at a rotation (SHF-012), in which case the day's slot decides the shift.
 * A {@link ResolutionContext} lets batch jobs load the configuration once per tenant.
 */
@Service
public class ShiftResolutionService {

    private final ShiftRepository shiftRepository;
    private final ShiftPolicyRepository policyRepository;
    private final CompanyDefaultShiftRepository companyShiftRepository;
    private final BranchShiftAssignmentRepository branchShiftRepository;
    private final DepartmentShiftAssignmentRepository deptShiftRepository;
    private final EmployeeShiftAssignmentRepository empShiftRepository;
    private final WeeklyOffConfigurationRepository weeklyOffRepository;
    private final ShiftRotationRepository rotationRepository;
    private final ShiftRotationSlotRepository slotRepository;

    public ShiftResolutionService(
        ShiftRepository shiftRepository,
        ShiftPolicyRepository policyRepository,
        CompanyDefaultShiftRepository companyShiftRepository,
        BranchShiftAssignmentRepository branchShiftRepository,
        DepartmentShiftAssignmentRepository deptShiftRepository,
        EmployeeShiftAssignmentRepository empShiftRepository,
        WeeklyOffConfigurationRepository weeklyOffRepository,
        ShiftRotationRepository rotationRepository,
        ShiftRotationSlotRepository slotRepository
    ) {
        this.shiftRepository = shiftRepository;
        this.policyRepository = policyRepository;
        this.companyShiftRepository = companyShiftRepository;
        this.branchShiftRepository = branchShiftRepository;
        this.deptShiftRepository = deptShiftRepository;
        this.empShiftRepository = empShiftRepository;
        this.weeklyOffRepository = weeklyOffRepository;
        this.rotationRepository = rotationRepository;
        this.slotRepository = slotRepository;
    }

    /** Immutable snapshot of a tenant's shift configuration. */
    public record ResolutionContext(
        Map<UUID, Shift> shifts,
        Map<UUID, ShiftPolicy> policies,
        ShiftPolicy defaultPolicy,
        List<EmployeeShiftAssignment> employeeAssignments,
        List<DepartmentShiftAssignment> departmentAssignments,
        List<BranchShiftAssignment> branchAssignments,
        List<CompanyDefaultShift> companyAssignments,
        List<WeeklyOffConfiguration> weeklyOffs,
        Map<UUID, ShiftRotation> rotations,
        Map<UUID, List<UUID>> rotationSlots
    ) {}

    @Transactional(readOnly = true)
    public ResolutionContext loadContext(UUID tenantId) {
        Map<UUID, Shift> shifts = shiftRepository.findAllByTenantIdOrderByStartTimeAsc(tenantId).stream()
            .collect(Collectors.toMap(Shift::getId, s -> s));
        Map<UUID, ShiftPolicy> policies = policyRepository.findAllByTenantIdOrderByIsDefaultDescNameAsc(tenantId).stream()
            .collect(Collectors.toMap(ShiftPolicy::getId, p -> p));
        ShiftPolicy defaultPolicy = policies.values().stream().filter(ShiftPolicy::isDefault).findFirst().orElse(null);
        Map<UUID, ShiftRotation> rotations = rotationRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .filter(ShiftRotation::isActive)
            .collect(Collectors.toMap(ShiftRotation::getId, r -> r));
        Map<UUID, List<UUID>> slots = slotRepository.findAllByTenantIdOrderByRotationIdAscSlotIndexAsc(tenantId).stream()
            .collect(Collectors.groupingBy(ShiftRotationSlot::getRotationId,
                Collectors.mapping(ShiftRotationSlot::getShiftId, Collectors.toCollection(ArrayList::new))));
        return new ResolutionContext(shifts, policies, defaultPolicy,
            empShiftRepository.findAllByTenantIdAndIsActiveTrue(tenantId),
            deptShiftRepository.findAllByTenantIdAndIsActiveTrue(tenantId),
            branchShiftRepository.findAllByTenantIdAndIsActiveTrue(tenantId),
            companyShiftRepository.findAllByTenantIdAndIsActiveTrue(tenantId),
            weeklyOffRepository.findAllByTenantId(tenantId),
            rotations, slots);
    }

    @Transactional(readOnly = true)
    public ResolvedShiftResult resolve(UUID tenantId, ShiftSubject subject, LocalDate date) {
        return resolve(loadContext(tenantId), subject, date);
    }

    /** Pure, side-effect free resolution (unit-testable without a database). */
    public static ResolvedShiftResult resolve(ResolutionContext ctx, ShiftSubject subject, LocalDate date) {
        WeeklyOffConfiguration weeklyOff = resolveWeeklyOff(subject, ctx.weeklyOffs());
        return Stream.<Optional<ResolvedShiftResult>>of(
                match(ctx, ctx.employeeAssignments(), a -> subject.employeeId().equals(a.getTargetId()), ShiftEnums.ShiftAssignmentLevel.Employee, date, weeklyOff),
                match(ctx, ctx.departmentAssignments(), a -> subject.departmentId().equals(a.getTargetId()), ShiftEnums.ShiftAssignmentLevel.Department, date, weeklyOff),
                match(ctx, ctx.branchAssignments(), a -> subject.branchId().equals(a.getTargetId()), ShiftEnums.ShiftAssignmentLevel.Branch, date, weeklyOff),
                match(ctx, ctx.companyAssignments(), a -> true, ShiftEnums.ShiftAssignmentLevel.Company, date, weeklyOff))
            .flatMap(Optional::stream)
            .findFirst()
            .orElseGet(() -> new ResolvedShiftResult(true, null, null, ctx.defaultPolicy(), weeklyOff, false));
    }

    private static <A extends ShiftAssignmentRule> Optional<ResolvedShiftResult> match(
        ResolutionContext ctx, List<A> assignments, Predicate<A> appliesToSubject,
        ShiftEnums.ShiftAssignmentLevel level, LocalDate date, WeeklyOffConfiguration weeklyOff
    ) {
        return assignments.stream()
            .filter(a -> appliesToSubject.test(a) && a.covers(date) && isResolvable(ctx, a))
            .max(Comparator.comparing(ShiftAssignmentRule::getEffectiveFrom))
            .map(a -> {
                ShiftPolicy policy = a.getShiftPolicyId() != null
                    ? ctx.policies().getOrDefault(a.getShiftPolicyId(), ctx.defaultPolicy())
                    : ctx.defaultPolicy();
                if (a.getRotationId() == null) {
                    return new ResolvedShiftResult(false, level, ctx.shifts().get(a.getShiftId()), policy, weeklyOff, false);
                }
                UUID slotShift = rotationSlot(ctx.rotations().get(a.getRotationId()), ctx.rotationSlots().get(a.getRotationId()), date);
                return slotShift == null
                    ? new ResolvedShiftResult(false, level, null, policy, weeklyOff, true)
                    : new ResolvedShiftResult(false, level, ctx.shifts().get(slotShift), policy, weeklyOff, false);
            });
    }

    private static boolean isResolvable(ResolutionContext ctx, ShiftAssignmentRule a) {
        if (a.getRotationId() != null) {
            List<UUID> slots = ctx.rotationSlots().get(a.getRotationId());
            return ctx.rotations().containsKey(a.getRotationId()) && slots != null && !slots.isEmpty()
                && slots.stream().allMatch(id -> id == null || ctx.shifts().containsKey(id));
        }
        return a.getShiftId() != null && ctx.shifts().containsKey(a.getShiftId());
    }

    /** Shift of the rotation slot for {@code date}; {@code null} means a rest day. */
    static UUID rotationSlot(ShiftRotation rotation, List<UUID> slots, LocalDate date) {
        long offset = ChronoUnit.DAYS.between(rotation.getAnchorDate(), date);
        return slots.get((int) Math.floorMod(offset, slots.size()));
    }

    /** Weekly off for the date; without any configuration every day is a working day. */
    public static boolean isWeeklyOffDate(WeeklyOffConfiguration config, LocalDate date) {
        if (config == null) {
            return false;
        }
        return switch (date.getDayOfWeek()) {
            case SUNDAY -> config.isSundayOff();
            case MONDAY -> config.isMondayOff();
            case TUESDAY -> config.isTuesdayOff();
            case WEDNESDAY -> config.isWednesdayOff();
            case THURSDAY -> config.isThursdayOff();
            case FRIDAY -> config.isFridayOff();
            case SATURDAY -> isSaturdayOff(config, date);
        };
    }

    private static boolean isSaturdayOff(WeeklyOffConfiguration config, LocalDate date) {
        if (config.getAlternateSaturdayPattern() == ShiftEnums.AlternateSaturdayPattern.None) {
            return config.isSaturdayOff();
        }
        int occurrence = ((date.getDayOfMonth() - 1) / 7) + 1;
        return switch (config.getAlternateSaturdayPattern()) {
            case SecondAndFourth -> occurrence == 2 || occurrence == 4;
            case OddSaturdays -> occurrence == 1 || occurrence == 3 || occurrence == 5;
            default -> config.isSaturdayOff();
        };
    }

    private static WeeklyOffConfiguration resolveWeeklyOff(ShiftSubject subject, List<WeeklyOffConfiguration> configs) {
        if (configs == null || configs.isEmpty()) {
            return null;
        }
        return Stream.<Predicate<WeeklyOffConfiguration>>of(
                c -> c.getScopeLevel() == ShiftEnums.ShiftAssignmentLevel.Employee && subject.employeeId().equals(c.getScopeEntityId()),
                c -> c.getScopeLevel() == ShiftEnums.ShiftAssignmentLevel.Department && subject.departmentId().equals(c.getScopeEntityId()),
                c -> c.getScopeLevel() == ShiftEnums.ShiftAssignmentLevel.Branch && subject.branchId().equals(c.getScopeEntityId()),
                c -> c.getScopeLevel() == ShiftEnums.ShiftAssignmentLevel.Company)
            .map(rule -> configs.stream().filter(rule).findFirst())
            .flatMap(Optional::stream)
            .findFirst()
            .orElse(null);
    }
}
