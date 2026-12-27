package com.hrm.api.workforce.service;

import com.hrm.api.employees.domain.EmployeeEnums.EmploymentStatus;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.recruitment.service.RecruitmentQueryService;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.workforce.domain.HeadcountPlan;
import com.hrm.api.workforce.dto.WorkforceDtos.DepartmentAttritionDto;
import com.hrm.api.workforce.dto.WorkforceDtos.DepartmentPlanDto;
import com.hrm.api.workforce.dto.WorkforceDtos.HeadcountPlanDto;
import com.hrm.api.workforce.dto.WorkforceDtos.MonthlyMovementDto;
import com.hrm.api.workforce.dto.WorkforceDtos.SaveHeadcountPlanRequest;
import com.hrm.api.workforce.dto.WorkforceDtos.TenureBucketDto;
import com.hrm.api.workforce.dto.WorkforceDtos.WorkforceInsightsDto;
import com.hrm.api.workforce.repository.HeadcountPlanRepository;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Workforce planning (headcount plans per department) and advanced HR analytics: plan vs. actual vs.
 * open requisitions, monthly joiners/leavers, attrition by department and tenure distribution.
 */
@Service
public class WorkforceService {

    private static final Set<EmploymentStatus> ON_ROLL = Set.of(EmploymentStatus.Active, EmploymentStatus.OnNotice);
    private static final double PERCENT = 100.0;

    private final HeadcountPlanRepository planRepository;
    private final EmployeeDirectory employees;
    private final OrganizationDirectory organization;
    private final RecruitmentQueryService recruitment;
    private final AuditService auditService;
    private final TenantClock clock;
    private final List<Integer> tenureBuckets;

    public WorkforceService(
        HeadcountPlanRepository planRepository,
        EmployeeDirectory employees,
        OrganizationDirectory organization,
        RecruitmentQueryService recruitment,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.planRepository = planRepository;
        this.employees = employees;
        this.organization = organization;
        this.recruitment = recruitment;
        this.auditService = auditService;
        this.clock = clock;
        this.tenureBuckets = properties.dashboard().tenureBucketYears().stream().distinct().sorted().toList();
    }

    // ---- Plans -------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<HeadcountPlanDto> getPlans(Integer year) {
        UUID tenantId = TenantContext.requireTenantId();
        return toDtos(tenantId, planRepository.findAllByTenantIdAndPlanYearOrderByDepartmentIdAsc(tenantId, yearOrCurrent(tenantId, year)));
    }

    @Transactional
    public Result<HeadcountPlanDto> savePlan(UUID id, SaveHeadcountPlanRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<HeadcountPlan> target = id == null ? Result.success(newPlan(tenantId))
            : Result.of(planRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("WFP-001", "Headcount plan not found."));
        return target.flatMap(plan -> {
            boolean orgValid = organization.departmentNames(tenantId).containsKey(req.departmentId())
                && (req.branchId() == null || organization.branchNames(tenantId).containsKey(req.branchId()))
                && (req.designationId() == null || organization.designationTitles(tenantId).containsKey(req.designationId()));
            if (!orgValid) {
                return Result.failure(DomainError.notFound("WFP-002", "Department, branch or designation not found."));
            }
            boolean duplicate = planRepository.findAllByTenantIdAndPlanYearOrderByDepartmentIdAsc(tenantId, req.planYear()).stream()
                .anyMatch(p -> !p.getId().equals(plan.getId()) && p.getDepartmentId().equals(req.departmentId())
                    && Objects.equals(p.getBranchId(), req.branchId()) && Objects.equals(p.getDesignationId(), req.designationId()));
            if (duplicate) {
                return Result.failure(DomainError.conflict("WFP-003", "A plan already exists for this year and scope."));
            }
            HeadcountPlanDto before = id == null ? null : toDtos(tenantId, List.of(plan)).getFirst();
            plan.setPlanYear(req.planYear());
            plan.setDepartmentId(req.departmentId());
            plan.setBranchId(req.branchId());
            plan.setDesignationId(req.designationId());
            plan.setPlannedHeadcount(req.plannedHeadcount());
            plan.setBudgetAmount(req.budgetAmount() == null ? null : req.budgetAmount().setScale(2, RoundingMode.HALF_UP));
            plan.setNotes(req.notes() == null ? "" : req.notes().trim());
            planRepository.save(plan);
            HeadcountPlanDto after = toDtos(tenantId, List.of(plan)).getFirst();
            auditService.record(tenantId, "HeadcountPlan", plan.getId(), id == null ? "Create" : "Update", before, after);
            return Result.success(after);
        });
    }

    @Transactional
    public Result<Void> deletePlan(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return Result.of(planRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("WFP-001", "Headcount plan not found."))
            .map(plan -> {
                HeadcountPlanDto before = toDtos(tenantId, List.of(plan)).getFirst();
                planRepository.delete(plan);
                auditService.record(tenantId, "HeadcountPlan", id, "Delete", before, null);
                return null;
            });
    }

    private static HeadcountPlan newPlan(UUID tenantId) {
        HeadcountPlan plan = new HeadcountPlan();
        plan.setTenantId(tenantId);
        return plan;
    }

    // ---- Insights ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public WorkforceInsightsDto getInsights(Integer requestedYear) {
        UUID tenantId = TenantContext.requireTenantId();
        LocalDate today = clock.today(tenantId);
        int year = yearOrCurrent(tenantId, requestedYear);
        List<EmployeeProfileView> people = employees.profiles(tenantId, null, null);
        Map<UUID, String> departments = organization.departmentNames(tenantId);

        Map<UUID, Long> planned = planRepository.findAllByTenantIdAndPlanYearOrderByDepartmentIdAsc(tenantId, year).stream()
            .collect(Collectors.groupingBy(HeadcountPlan::getDepartmentId, Collectors.summingLong(HeadcountPlan::getPlannedHeadcount)));
        Map<UUID, Long> active = people.stream().filter(p -> onRoll(p, today))
            .collect(Collectors.groupingBy(EmployeeProfileView::departmentId, Collectors.counting()));
        Map<UUID, Long> open = recruitment.openPositionsByDepartment(tenantId);
        Set<UUID> departmentIds = new HashSet<>(planned.keySet());
        departmentIds.addAll(active.keySet());
        departmentIds.addAll(open.keySet());
        departmentIds.remove(null);
        List<DepartmentPlanDto> plans = departmentIds.stream().map(d -> {
            long p = planned.getOrDefault(d, 0L);
            long a = active.getOrDefault(d, 0L);
            long o = open.getOrDefault(d, 0L);
            return new DepartmentPlanDto(d, departments.getOrDefault(d, ""), p, a, o, p - a - o);
        }).sorted((x, y) -> x.departmentName().compareToIgnoreCase(y.departmentName())).toList();

        int lastMonth = year < today.getYear() ? 12 : year == today.getYear() ? today.getMonthValue() : 0;
        List<MonthlyMovementDto> months = new ArrayList<>();
        Map<UUID, Long> leaversByDepartment = new HashMap<>();
        Map<UUID, Double> headcountSumByDepartment = new HashMap<>();
        long joiners = 0;
        long leavers = 0;
        double headcountSum = 0;
        for (int m = 1; m <= lastMonth; m++) {
            YearMonth month = YearMonth.of(year, m);
            LocalDate start = month.atDay(1);
            LocalDate end = month.atEndOfMonth();
            long monthJoiners = people.stream().filter(p -> within(p.joiningDate(), start, end)).count();
            List<EmployeeProfileView> monthLeavers = people.stream().filter(p -> within(p.exitDate(), start, end)).toList();
            List<EmployeeProfileView> atEnd = people.stream().filter(p -> employedOn(p, end)).toList();
            months.add(new MonthlyMovementDto(m, monthJoiners, monthLeavers.size(), atEnd.size()));
            joiners += monthJoiners;
            leavers += monthLeavers.size();
            headcountSum += atEnd.size();
            monthLeavers.forEach(p -> leaversByDepartment.merge(p.departmentId(), 1L, Long::sum));
            atEnd.forEach(p -> headcountSumByDepartment.merge(p.departmentId(), 1.0, Double::sum));
        }
        final int monthsCounted = lastMonth;
        double averageHeadcount = monthsCounted == 0 ? 0 : headcountSum / monthsCounted;
        Set<UUID> attritionDepartments = new HashSet<>(leaversByDepartment.keySet());
        attritionDepartments.addAll(headcountSumByDepartment.keySet());
        attritionDepartments.remove(null);
        List<DepartmentAttritionDto> attrition = attritionDepartments.stream().map(d -> {
            double avg = monthsCounted == 0 ? 0 : headcountSumByDepartment.getOrDefault(d, 0.0) / monthsCounted;
            long left = leaversByDepartment.getOrDefault(d, 0L);
            return new DepartmentAttritionDto(d, departments.getOrDefault(d, ""), left, round1(avg), rate(left, avg));
        }).sorted((x, y) -> Double.compare(y.attritionRatePercent(), x.attritionRatePercent())).toList();

        return new WorkforceInsightsDto(year, active.values().stream().mapToLong(Long::longValue).sum(),
            planned.values().stream().mapToLong(Long::longValue).sum(), open.values().stream().mapToLong(Long::longValue).sum(),
            joiners, leavers, round1(averageHeadcount), rate(leavers, averageHeadcount), plans, months, attrition, tenure(people, today));
    }

    private List<TenureBucketDto> tenure(List<EmployeeProfileView> people, LocalDate today) {
        long[] counts = new long[tenureBuckets.size() + 1];
        people.stream().filter(p -> onRoll(p, today) && p.joiningDate() != null && !p.joiningDate().isAfter(today)).forEach(p -> {
            long years = ChronoUnit.YEARS.between(p.joiningDate(), today);
            int bucket = 0;
            while (bucket < tenureBuckets.size() && years >= tenureBuckets.get(bucket)) {
                bucket++;
            }
            counts[bucket]++;
        });
        List<TenureBucketDto> out = new ArrayList<>();
        for (int i = 0; i <= tenureBuckets.size(); i++) {
            String label = i == 0 ? "< " + tenureBuckets.getFirst() + " yr"
                : i == tenureBuckets.size() ? tenureBuckets.getLast() + "+ yrs"
                : tenureBuckets.get(i - 1) + "-" + tenureBuckets.get(i) + " yrs";
            out.add(new TenureBucketDto(label, counts[i]));
        }
        return out;
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private int yearOrCurrent(UUID tenantId, Integer year) {
        return year != null ? year : clock.today(tenantId).getYear();
    }

    private static boolean onRoll(EmployeeProfileView p, LocalDate day) {
        return ON_ROLL.contains(p.employmentStatus()) && employedOn(p, day);
    }

    private static boolean employedOn(EmployeeProfileView p, LocalDate day) {
        return (p.joiningDate() == null || !p.joiningDate().isAfter(day)) && (p.exitDate() == null || p.exitDate().isAfter(day));
    }

    private static boolean within(LocalDate date, LocalDate start, LocalDate end) {
        return date != null && !date.isBefore(start) && !date.isAfter(end);
    }

    private static double rate(long leavers, double averageHeadcount) {
        return averageHeadcount == 0 ? 0 : round1(leavers / averageHeadcount * PERCENT);
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private List<HeadcountPlanDto> toDtos(UUID tenantId, List<HeadcountPlan> plans) {
        Map<UUID, String> departments = organization.departmentNames(tenantId);
        Map<UUID, String> branches = organization.branchNames(tenantId);
        Map<UUID, String> designations = organization.designationTitles(tenantId);
        return plans.stream().map(p -> new HeadcountPlanDto(p.getId(), p.getPlanYear(), p.getDepartmentId(),
            departments.getOrDefault(p.getDepartmentId(), ""), p.getBranchId(), p.getBranchId() == null ? null : branches.getOrDefault(p.getBranchId(), ""),
            p.getDesignationId(), p.getDesignationId() == null ? null : designations.getOrDefault(p.getDesignationId(), ""),
            p.getPlannedHeadcount(), p.getBudgetAmount(), p.getNotes())).toList();
    }
}
