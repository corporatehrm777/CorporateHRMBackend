package com.hrm.api.performance.service;

import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.domain.EmployeeEnums.EmploymentStatus;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.service.EmployeeAccessScope;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.performance.domain.Goal;
import com.hrm.api.performance.domain.PerformanceEnums.CycleStatus;
import com.hrm.api.performance.domain.PerformanceEnums.GoalStatus;
import com.hrm.api.performance.domain.PerformanceEnums.ReviewStatus;
import com.hrm.api.performance.domain.PerformanceReview;
import com.hrm.api.performance.domain.ReviewCycle;
import com.hrm.api.performance.dto.PerformanceDtos.GoalDto;
import com.hrm.api.performance.dto.PerformanceDtos.PerformanceReviewDto;
import com.hrm.api.performance.dto.PerformanceDtos.ReviewCycleDto;
import com.hrm.api.performance.dto.PerformanceDtos.SaveGoalRequest;
import com.hrm.api.performance.dto.PerformanceDtos.SaveReviewCycleRequest;
import com.hrm.api.performance.dto.PerformanceDtos.SubmitReviewRequest;
import com.hrm.api.performance.repository.GoalRepository;
import com.hrm.api.performance.repository.PerformanceReviewRepository;
import com.hrm.api.performance.repository.ReviewCycleRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.domain.StatusFlow;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog.Performance;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Goals (own / team / company scope) and review cycles: launching a cycle opens one review per active
 * employee; the employee submits a self review, then the reporting manager (or HR) completes it.
 */
@Service
public class PerformanceService {

    private static final List<String> ALL_SCOPE = List.of(Performance.MANAGE);
    private static final List<String> TEAM_SCOPE = List.of(Performance.TEAM);
    private static final Set<EmploymentStatus> REVIEWABLE = Set.of(EmploymentStatus.Active, EmploymentStatus.OnNotice);
    private static final StatusFlow<CycleStatus> CYCLE_FLOW = StatusFlow.of(CycleStatus.class)
        .allow(CycleStatus.Draft, CycleStatus.Active)
        .allow(CycleStatus.Active, CycleStatus.Closed)
        .build();
    private static final int FULL_WEIGHT = 100;

    private final ReviewCycleRepository cycleRepository;
    private final GoalRepository goalRepository;
    private final PerformanceReviewRepository reviewRepository;
    private final EmployeeDirectory employees;
    private final EmployeeAccessScope accessScope;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final TenantClock clock;
    private final int listLimit;

    public PerformanceService(
        ReviewCycleRepository cycleRepository,
        GoalRepository goalRepository,
        PerformanceReviewRepository reviewRepository,
        EmployeeDirectory employees,
        EmployeeAccessScope accessScope,
        NotificationService notifications,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.cycleRepository = cycleRepository;
        this.goalRepository = goalRepository;
        this.reviewRepository = reviewRepository;
        this.employees = employees;
        this.accessScope = accessScope;
        this.notifications = notifications;
        this.auditService = auditService;
        this.clock = clock;
        this.listLimit = properties.limits().workflowListLimit();
    }

    // ---- Review cycles -----------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ReviewCycleDto> getCycles() {
        UUID tenantId = TenantContext.requireTenantId();
        return cycleRepository.findAllByTenantIdOrderByPeriodStartDesc(tenantId).stream().map(c -> toCycleDto(tenantId, c)).toList();
    }

    @Transactional
    public Result<ReviewCycleDto> createCycle(SaveReviewCycleRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        ReviewCycle cycle = new ReviewCycle();
        cycle.setTenantId(tenantId);
        return saveCycle(tenantId, cycle, req, null);
    }

    @Transactional
    public Result<ReviewCycleDto> updateCycle(UUID id, SaveReviewCycleRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findCycle(tenantId, id)
            .flatMap(c -> Result.unless(c.getStatus() != CycleStatus.Draft,
                DomainError.conflict("PRF-002", "Only draft cycles can be edited.")).map(ok -> c))
            .flatMap(c -> saveCycle(tenantId, c, req, toCycleDto(tenantId, c)));
    }

    private Result<ReviewCycleDto> saveCycle(UUID tenantId, ReviewCycle cycle, SaveReviewCycleRequest req, ReviewCycleDto before) {
        boolean ordered = !req.periodEnd().isBefore(req.periodStart()) && !req.selfReviewDue().isBefore(req.periodStart())
            && !req.managerReviewDue().isBefore(req.selfReviewDue());
        if (!ordered) {
            return Result.failure(DomainError.validation("PRF-003", "Dates must run period start <= self review due <= manager review due, and end >= start."));
        }
        cycle.setName(req.name().trim());
        cycle.setPeriodStart(req.periodStart());
        cycle.setPeriodEnd(req.periodEnd());
        cycle.setSelfReviewDue(req.selfReviewDue());
        cycle.setManagerReviewDue(req.managerReviewDue());
        cycle.setRatingScaleMax(req.ratingScaleMax());
        cycleRepository.save(cycle);
        ReviewCycleDto after = toCycleDto(tenantId, cycle);
        auditService.record(tenantId, "ReviewCycle", cycle.getId(), before == null ? "Create" : "Update", before, after);
        return Result.success(after);
    }

    /** Opens one review per active employee, with the current reporting manager as reviewer. */
    @Transactional
    public Result<ReviewCycleDto> launchCycle(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return findCycle(tenantId, id)
            .flatMap(c -> CYCLE_FLOW.check(c.getStatus(), CycleStatus.Active, "PRF-004").map(ok -> c))
            .map(cycle -> {
                List<EmployeeProfileView> eligible = employees.profiles(tenantId, null, null).stream()
                    .filter(p -> REVIEWABLE.contains(p.employmentStatus()))
                    .filter(p -> p.joiningDate() == null || !p.joiningDate().isAfter(cycle.getPeriodEnd()))
                    .toList();
                for (EmployeeProfileView p : eligible) {
                    PerformanceReview review = new PerformanceReview();
                    review.setTenantId(tenantId);
                    review.setReviewCycleId(cycle.getId());
                    review.setEmployeeId(p.id());
                    review.setReviewerEmployeeId(p.reportingManagerId());
                    reviewRepository.save(review);
                }
                cycle.setStatus(CycleStatus.Active);
                cycleRepository.save(cycle);
                notifications.notifyEmployees(tenantId, eligible.stream().map(EmployeeProfileView::id).toList(),
                    NotificationEventType.ReviewCycleLaunched, "Review cycle started: " + cycle.getName(),
                    "Submit your self review by " + cycle.getSelfReviewDue() + ".", "ReviewCycle", cycle.getId().toString());
                ReviewCycleDto dto = toCycleDto(tenantId, cycle);
                auditService.record(tenantId, "ReviewCycle", cycle.getId(), "Launch", null, dto);
                return dto;
            });
    }

    @Transactional
    public Result<ReviewCycleDto> closeCycle(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return findCycle(tenantId, id)
            .flatMap(c -> CYCLE_FLOW.check(c.getStatus(), CycleStatus.Closed, "PRF-005").map(ok -> c))
            .map(cycle -> {
                cycle.setStatus(CycleStatus.Closed);
                cycleRepository.save(cycle);
                ReviewCycleDto dto = toCycleDto(tenantId, cycle);
                auditService.record(tenantId, "ReviewCycle", cycle.getId(), "Close", null, dto);
                return dto;
            });
    }

    // ---- Goals -------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<GoalDto> getGoals() {
        UUID tenantId = TenantContext.requireTenantId();
        VisibleEmployees visible = accessScope.resolve(tenantId, ALL_SCOPE, TEAM_SCOPE);
        PageRequest page = PageRequest.of(0, listLimit);
        List<Goal> goals = visible.all() ? goalRepository.findAllByTenantIdOrderByCreatedAtUtcDesc(tenantId, page)
            : visible.ids().isEmpty() ? List.of() : goalRepository.findAllByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(tenantId, visible.ids(), page);
        return toGoalDtos(tenantId, goals);
    }

    @Transactional
    public Result<GoalDto> createGoal(SaveGoalRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Goal goal = new Goal();
        goal.setTenantId(tenantId);
        return saveGoal(tenantId, goal, req, null);
    }

    @Transactional
    public Result<GoalDto> updateGoal(UUID id, SaveGoalRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Goal goal = goalRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (goal == null || !accessScope.resolve(tenantId, ALL_SCOPE, TEAM_SCOPE).canSee(goal.getEmployeeId())) {
            return Result.failure(DomainError.notFound("PRF-006", "Goal not found."));
        }
        return saveGoal(tenantId, goal, req, toGoalDtos(tenantId, List.of(goal)).getFirst());
    }

    private Result<GoalDto> saveGoal(UUID tenantId, Goal goal, SaveGoalRequest req, GoalDto before) {
        if (!accessScope.resolve(tenantId, ALL_SCOPE, TEAM_SCOPE).canSee(req.employeeId()) || !employees.employeeExists(tenantId, req.employeeId())) {
            return Result.failure(DomainError.forbidden("PRF-007", "You cannot set goals for this employee."));
        }
        if (req.reviewCycleId() != null) {
            ReviewCycle cycle = cycleRepository.findByIdAndTenantId(req.reviewCycleId(), tenantId).orElse(null);
            if (cycle == null || cycle.getStatus() == CycleStatus.Closed) {
                return Result.failure(DomainError.validation("PRF-008", "Goals can only be linked to an open review cycle."));
            }
            int otherWeight = goalRepository.findAllByTenantIdAndEmployeeIdAndReviewCycleId(tenantId, req.employeeId(), req.reviewCycleId()).stream()
                .filter(g -> !g.getId().equals(goal.getId()) && g.getStatus() != GoalStatus.Cancelled)
                .mapToInt(Goal::getWeightPercent).sum();
            if (req.status() != GoalStatus.Cancelled && otherWeight + req.weightPercent() > FULL_WEIGHT) {
                return Result.failure(DomainError.validation("PRF-009", "Goal weights in a cycle cannot exceed 100%. Remaining: " + (FULL_WEIGHT - otherWeight) + "%."));
            }
        }
        boolean newForSomeoneElse = before == null && !req.employeeId().equals(CurrentUser.getEmployeeIdOrNull());
        goal.setEmployeeId(req.employeeId());
        goal.setReviewCycleId(req.reviewCycleId());
        goal.setTitle(req.title().trim());
        goal.setDescription(req.description() == null ? "" : req.description().trim());
        goal.setWeightPercent(req.weightPercent());
        goal.setTargetDate(req.targetDate());
        goal.setProgressPercent(req.status() == GoalStatus.Completed ? FULL_WEIGHT : req.progressPercent());
        goal.setStatus(req.status());
        goalRepository.save(goal);
        GoalDto after = toGoalDtos(tenantId, List.of(goal)).getFirst();
        if (newForSomeoneElse) {
            notifications.notifyEmployee(tenantId, req.employeeId(), NotificationEventType.GoalAssigned, "New goal: " + goal.getTitle(),
                "A goal was added to your plan.", "Goal", goal.getId().toString());
        }
        auditService.record(tenantId, "Goal", goal.getId(), before == null ? "Create" : "Update", before, after);
        return Result.success(after);
    }

    // ---- Reviews -----------------------------------------------------------------------------

    /** Own reviews, reviews the caller must complete, and (for HR) every review of the selected cycle. */
    @Transactional(readOnly = true)
    public List<PerformanceReviewDto> getReviews(UUID cycleId) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        Map<UUID, PerformanceReview> rows = new LinkedHashMap<>();
        if (cycleId != null && CurrentUser.hasPermission(Performance.MANAGE)) {
            reviewRepository.findAllByTenantIdAndReviewCycleId(tenantId, cycleId).forEach(r -> rows.put(r.getId(), r));
        }
        if (me != null) {
            Stream.concat(reviewRepository.findAllByTenantIdAndEmployeeIdIn(tenantId, List.of(me)).stream(),
                    reviewRepository.findAllByTenantIdAndReviewerEmployeeId(tenantId, me).stream())
                .filter(r -> cycleId == null || r.getReviewCycleId().equals(cycleId))
                .forEach(r -> rows.putIfAbsent(r.getId(), r));
        }
        return toReviewDtos(tenantId, rows.values());
    }

    @Transactional
    public Result<PerformanceReviewDto> submitSelfReview(UUID id, SubmitReviewRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findReviewInActiveCycle(tenantId, id).flatMap(ctx -> {
            PerformanceReview review = ctx.review();
            if (!review.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull())) {
                return Result.failure(DomainError.forbidden("PRF-010", "Only the reviewed employee submits the self review."));
            }
            if (review.getStatus() != ReviewStatus.PendingSelf) {
                return Result.failure(DomainError.conflict("PRF-011", "The self review was already submitted."));
            }
            return checkRating(ctx.cycle(), req.rating()).map(ok -> {
                review.setSelfRating(req.rating());
                review.setSelfComments(req.comments().trim());
                review.setSelfSubmittedAtUtc(clock.now());
                review.setStatus(ReviewStatus.PendingManager);
                reviewRepository.save(review);
                if (review.getReviewerEmployeeId() != null) {
                    notifications.notifyEmployee(tenantId, review.getReviewerEmployeeId(), NotificationEventType.ReviewSubmitted,
                        "Self review submitted", "A team member submitted a self review for " + ctx.cycle().getName() + ".",
                        "PerformanceReview", review.getId().toString());
                }
                PerformanceReviewDto dto = toReviewDtos(tenantId, List.of(review)).getFirst();
                auditService.record(tenantId, "PerformanceReview", id, "SelfReview", null, dto);
                return dto;
            });
        });
    }

    @Transactional
    public Result<PerformanceReviewDto> submitManagerReview(UUID id, SubmitReviewRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findReviewInActiveCycle(tenantId, id).flatMap(ctx -> {
            PerformanceReview review = ctx.review();
            UUID me = CurrentUser.getEmployeeIdOrNull();
            boolean isReviewer = review.getReviewerEmployeeId() != null && review.getReviewerEmployeeId().equals(me);
            if (!isReviewer && !CurrentUser.hasPermission(Performance.MANAGE)) {
                return Result.failure(DomainError.forbidden("PRF-012", "Only the reviewer or HR completes this review."));
            }
            if (review.getEmployeeId().equals(me)) {
                return Result.failure(DomainError.forbidden("PRF-013", "You cannot complete your own review."));
            }
            if (review.getStatus() != ReviewStatus.PendingManager) {
                return Result.failure(DomainError.conflict("PRF-014", "The review is not awaiting the reviewer."));
            }
            return checkRating(ctx.cycle(), req.rating()).map(ok -> {
                review.setManagerRating(req.rating());
                review.setManagerComments(req.comments().trim());
                review.setManagerSubmittedAtUtc(clock.now());
                review.setStatus(ReviewStatus.Completed);
                reviewRepository.save(review);
                notifications.notifyEmployee(tenantId, review.getEmployeeId(), NotificationEventType.ReviewSubmitted,
                    "Review completed", "Your review for " + ctx.cycle().getName() + " is complete.", "PerformanceReview", review.getId().toString());
                PerformanceReviewDto dto = toReviewDtos(tenantId, List.of(review)).getFirst();
                auditService.record(tenantId, "PerformanceReview", id, "ManagerReview", null, dto);
                return dto;
            });
        });
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private record ReviewContext(PerformanceReview review, ReviewCycle cycle) {}

    private Result<ReviewContext> findReviewInActiveCycle(UUID tenantId, UUID id) {
        PerformanceReview review = reviewRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        ReviewCycle cycle = review == null ? null : cycleRepository.findByIdAndTenantId(review.getReviewCycleId(), tenantId).orElse(null);
        if (review == null || cycle == null) {
            return Result.failure(DomainError.notFound("PRF-015", "Review not found."));
        }
        return Result.unless(cycle.getStatus() != CycleStatus.Active, DomainError.conflict("PRF-016", "The review cycle is not active."))
            .map(ok -> new ReviewContext(review, cycle));
    }

    private static Result<Void> checkRating(ReviewCycle cycle, int rating) {
        return Result.unless(rating > cycle.getRatingScaleMax(),
            DomainError.validation("PRF-017", "Rating must be between 1 and " + cycle.getRatingScaleMax() + "."));
    }

    private Result<ReviewCycle> findCycle(UUID tenantId, UUID id) {
        return Result.of(cycleRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("PRF-001", "Review cycle not found."));
    }

    private ReviewCycleDto toCycleDto(UUID tenantId, ReviewCycle c) {
        List<PerformanceReview> reviews = c.getStatus() == CycleStatus.Draft ? List.of()
            : reviewRepository.findAllByTenantIdAndReviewCycleId(tenantId, c.getId());
        return new ReviewCycleDto(c.getId(), c.getName(), c.getPeriodStart(), c.getPeriodEnd(), c.getSelfReviewDue(), c.getManagerReviewDue(),
            c.getRatingScaleMax(), c.getStatus(), reviews.size(), reviews.stream().filter(r -> r.getStatus() == ReviewStatus.Completed).count());
    }

    private List<GoalDto> toGoalDtos(UUID tenantId, List<Goal> goals) {
        Map<UUID, String> names = employees.names(tenantId, goals.stream().map(Goal::getEmployeeId).collect(Collectors.toSet()));
        Map<UUID, String> cycles = cycleNames(tenantId, goals.stream().map(Goal::getReviewCycleId).filter(Objects::nonNull).collect(Collectors.toSet()));
        return goals.stream().map(g -> new GoalDto(g.getId(), g.getEmployeeId(), names.getOrDefault(g.getEmployeeId(), ""), g.getReviewCycleId(),
            g.getReviewCycleId() == null ? null : cycles.getOrDefault(g.getReviewCycleId(), ""), g.getTitle(), g.getDescription(),
            g.getWeightPercent(), g.getTargetDate(), g.getProgressPercent(), g.getStatus())).toList();
    }

    private List<PerformanceReviewDto> toReviewDtos(UUID tenantId, Collection<PerformanceReview> reviews) {
        Set<UUID> people = new HashSet<>();
        reviews.forEach(r -> {
            people.add(r.getEmployeeId());
            if (r.getReviewerEmployeeId() != null) {
                people.add(r.getReviewerEmployeeId());
            }
        });
        Map<UUID, String> names = employees.names(tenantId, people);
        Map<UUID, ReviewCycle> cycles = cycleRepository.findAllByTenantIdAndIdIn(tenantId,
            reviews.stream().map(PerformanceReview::getReviewCycleId).collect(Collectors.toSet())).stream()
            .collect(Collectors.toMap(ReviewCycle::getId, Function.identity()));
        List<PerformanceReviewDto> out = new ArrayList<>();
        for (PerformanceReview r : reviews) {
            ReviewCycle c = cycles.get(r.getReviewCycleId());
            out.add(new PerformanceReviewDto(r.getId(), r.getReviewCycleId(), c == null ? "" : c.getName(), c == null ? 0 : c.getRatingScaleMax(),
                r.getEmployeeId(), names.getOrDefault(r.getEmployeeId(), ""), r.getReviewerEmployeeId(),
                r.getReviewerEmployeeId() == null ? null : names.getOrDefault(r.getReviewerEmployeeId(), ""), r.getStatus(), r.getSelfRating(),
                r.getSelfComments(), r.getSelfSubmittedAtUtc(), r.getManagerRating(), r.getManagerComments(), r.getManagerSubmittedAtUtc()));
        }
        return out;
    }

    private Map<UUID, String> cycleNames(UUID tenantId, Set<UUID> ids) {
        return ids.isEmpty() ? Map.of() : cycleRepository.findAllByTenantIdAndIdIn(tenantId, ids).stream()
            .collect(Collectors.toMap(ReviewCycle::getId, ReviewCycle::getName));
    }
}
