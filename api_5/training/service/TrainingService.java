package com.hrm.api.training.service;

import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog.Training;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.training.domain.TrainingCourse;
import com.hrm.api.training.domain.TrainingEnrollment;
import com.hrm.api.training.domain.TrainingEnums.EnrollmentStatus;
import com.hrm.api.training.domain.TrainingEnums.SessionStatus;
import com.hrm.api.training.domain.TrainingSession;
import com.hrm.api.training.dto.TrainingDtos.EnrollRequest;
import com.hrm.api.training.dto.TrainingDtos.SaveTrainingCourseRequest;
import com.hrm.api.training.dto.TrainingDtos.SaveTrainingSessionRequest;
import com.hrm.api.training.dto.TrainingDtos.TrainingCourseDto;
import com.hrm.api.training.dto.TrainingDtos.TrainingEnrollmentDto;
import com.hrm.api.training.dto.TrainingDtos.TrainingSessionDto;
import com.hrm.api.training.dto.TrainingDtos.UpdateEnrollmentRequest;
import com.hrm.api.training.repository.TrainingCourseRepository;
import com.hrm.api.training.repository.TrainingEnrollmentRepository;
import com.hrm.api.training.repository.TrainingSessionRepository;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Training catalog, scheduled sessions with capacity, self or administrator enrollment and completion tracking. */
@Service
public class TrainingService {

    private static final Set<EnrollmentStatus> SEAT_HOLDING = Set.of(EnrollmentStatus.Enrolled, EnrollmentStatus.Attended, EnrollmentStatus.Completed);

    private final TrainingCourseRepository courseRepository;
    private final TrainingSessionRepository sessionRepository;
    private final TrainingEnrollmentRepository enrollmentRepository;
    private final EmployeeDirectory employees;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final TenantClock clock;
    private final int listLimit;

    public TrainingService(
        TrainingCourseRepository courseRepository,
        TrainingSessionRepository sessionRepository,
        TrainingEnrollmentRepository enrollmentRepository,
        EmployeeDirectory employees,
        NotificationService notifications,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.courseRepository = courseRepository;
        this.sessionRepository = sessionRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.employees = employees;
        this.notifications = notifications;
        this.auditService = auditService;
        this.clock = clock;
        this.listLimit = properties.limits().workflowListLimit();
    }

    // ---- Courses -----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<TrainingCourseDto> getCourses() {
        UUID tenantId = TenantContext.requireTenantId();
        return courseRepository.findAllByTenantIdOrderByTitleAsc(tenantId).stream().map(TrainingService::toCourseDto).toList();
    }

    @Transactional
    public Result<TrainingCourseDto> saveCourse(UUID id, SaveTrainingCourseRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<TrainingCourse> target = id == null ? Result.success(newCourse(tenantId))
            : Result.of(courseRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("TRN-001", "Course not found."));
        return target.flatMap(course -> {
            String code = req.code().trim().toUpperCase(Locale.ROOT);
            if (courseRepository.existsByTenantIdAndCodeIgnoreCaseAndIdNot(tenantId, code, course.getId())) {
                return Result.failure(DomainError.conflict("TRN-002", "A course with code " + code + " already exists."));
            }
            TrainingCourseDto before = id == null ? null : toCourseDto(course);
            course.setCode(code);
            course.setTitle(req.title().trim());
            course.setDescription(req.description() == null ? "" : req.description().trim());
            course.setCategory(req.category() == null ? "" : req.category().trim());
            course.setDurationHours(req.durationHours().setScale(2, RoundingMode.HALF_UP));
            course.setMandatory(req.isMandatory());
            course.setActive(req.isActive());
            courseRepository.save(course);
            TrainingCourseDto after = toCourseDto(course);
            auditService.record(tenantId, "TrainingCourse", course.getId(), id == null ? "Create" : "Update", before, after);
            return Result.success(after);
        });
    }

    private static TrainingCourse newCourse(UUID tenantId) {
        TrainingCourse course = new TrainingCourse();
        course.setTenantId(tenantId);
        return course;
    }

    // ---- Sessions ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<TrainingSessionDto> getSessions() {
        UUID tenantId = TenantContext.requireTenantId();
        return toSessionDtos(tenantId, sessionRepository.findAllByTenantIdOrderByStartsAtUtcDesc(tenantId, PageRequest.of(0, listLimit)));
    }

    @Transactional
    public Result<TrainingSessionDto> saveSession(UUID id, SaveTrainingSessionRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<TrainingSession> target = id == null ? Result.success(newSession(tenantId))
            : Result.of(sessionRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("TRN-003", "Session not found."));
        return target.flatMap(session -> {
            TrainingCourse course = courseRepository.findByIdAndTenantId(req.trainingCourseId(), tenantId).orElse(null);
            if (course == null || !course.isActive()) {
                return Result.failure(DomainError.notFound("TRN-004", "Active course not found."));
            }
            if (!req.endsAtUtc().isAfter(req.startsAtUtc())) {
                return Result.failure(DomainError.validation("TRN-005", "The session must end after it starts."));
            }
            long seats = id == null ? 0 : enrollmentRepository.countByTenantIdAndTrainingSessionIdAndStatusIn(tenantId, session.getId(), SEAT_HOLDING);
            if (req.capacity() < seats) {
                return Result.failure(DomainError.validation("TRN-006", "Capacity cannot be below the " + seats + " seats already taken."));
            }
            session.setTrainingCourseId(course.getId());
            session.setStartsAtUtc(req.startsAtUtc());
            session.setEndsAtUtc(req.endsAtUtc());
            session.setTrainer(req.trainer().trim());
            session.setDeliveryMode(req.deliveryMode());
            session.setLocation(req.location() == null ? "" : req.location().trim());
            session.setCapacity(req.capacity());
            session.setStatus(req.status());
            sessionRepository.save(session);
            TrainingSessionDto dto = toSessionDtos(tenantId, List.of(session)).getFirst();
            auditService.record(tenantId, "TrainingSession", session.getId(), id == null ? "Create" : "Update", null, dto);
            return Result.success(dto);
        });
    }

    private static TrainingSession newSession(UUID tenantId) {
        TrainingSession session = new TrainingSession();
        session.setTenantId(tenantId);
        return session;
    }

    // ---- Enrollments -------------------------------------------------------------------------

    @Transactional
    public Result<List<TrainingEnrollmentDto>> enroll(UUID sessionId, EnrollRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        boolean admin = CurrentUser.hasPermission(Training.MANAGE);
        Set<UUID> targets = req == null || req.employeeIds() == null || req.employeeIds().isEmpty()
            ? (me == null ? Set.of() : Set.of(me)) : new LinkedHashSet<>(req.employeeIds());
        if (targets.isEmpty()) {
            return Result.failure(DomainError.validation("TRN-007", "Choose who to enroll."));
        }
        if (!admin && !targets.equals(Set.of(me))) {
            return Result.failure(DomainError.forbidden("TRN-008", "You can only enroll yourself."));
        }
        if (employees.findAll(tenantId, targets).size() != targets.size()) {
            return Result.failure(DomainError.notFound("TRN-009", "One or more employees were not found."));
        }
        return Result.of(sessionRepository.findByIdAndTenantId(sessionId, tenantId), DomainError.notFound("TRN-003", "Session not found."))
            .flatMap(session -> Result.unless(session.getStatus() != SessionStatus.Scheduled || !session.getStartsAtUtc().isAfter(clock.now()),
                DomainError.validation("TRN-010", "Enrollment is only open for upcoming scheduled sessions.")).map(ok -> session))
            .flatMap(session -> {
                long seats = enrollmentRepository.countByTenantIdAndTrainingSessionIdAndStatusIn(tenantId, sessionId, SEAT_HOLDING);
                List<TrainingEnrollment> changed = new ArrayList<>();
                for (UUID employeeId : targets) {
                    TrainingEnrollment e = enrollmentRepository.findByTenantIdAndTrainingSessionIdAndEmployeeId(tenantId, sessionId, employeeId)
                        .orElseGet(() -> newEnrollment(tenantId, sessionId, employeeId));
                    if (e.getRowVersion() != null && SEAT_HOLDING.contains(e.getStatus())) {
                        continue;
                    }
                    if (seats >= session.getCapacity()) {
                        return Result.failure(DomainError.conflict("TRN-011", "The session is full."));
                    }
                    e.setStatus(EnrollmentStatus.Enrolled);
                    enrollmentRepository.save(e);
                    seats++;
                    changed.add(e);
                }
                List<TrainingEnrollmentDto> dtos = toEnrollmentDtos(tenantId, changed);
                List<UUID> others = changed.stream().map(TrainingEnrollment::getEmployeeId).filter(id -> !id.equals(me)).toList();
                notifications.notifyEmployees(tenantId, others, NotificationEventType.TrainingEnrollmentChanged, "Enrolled in training",
                    "You were enrolled in a training session starting " + session.getStartsAtUtc() + ".", "TrainingSession", sessionId.toString());
                auditService.record(tenantId, "TrainingSession", sessionId, "Enroll", null, dtos);
                return Result.success(dtos);
            });
    }

    @Transactional
    public Result<TrainingEnrollmentDto> cancelEnrollment(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return findEnrollment(tenantId, id)
            .flatMap(e -> Result.unless(!e.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull()) && !CurrentUser.hasPermission(Training.MANAGE),
                DomainError.notFound("TRN-012", "Enrollment not found.")).map(ok -> e))
            .flatMap(e -> Result.unless(e.getStatus() != EnrollmentStatus.Enrolled,
                DomainError.conflict("TRN-013", "Only active enrollments can be cancelled.")).map(ok -> e))
            .map(e -> {
                e.setStatus(EnrollmentStatus.Cancelled);
                enrollmentRepository.save(e);
                TrainingEnrollmentDto dto = toEnrollmentDtos(tenantId, List.of(e)).getFirst();
                auditService.record(tenantId, "TrainingEnrollment", id, "Cancel", null, dto);
                return dto;
            });
    }

    /** Attendance, completion and assessment are recorded by training administrators. */
    @Transactional
    public Result<TrainingEnrollmentDto> updateEnrollment(UUID id, UpdateEnrollmentRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findEnrollment(tenantId, id).map(e -> {
            e.setStatus(req.status());
            e.setScore(req.score());
            e.setFeedback(req.feedback() == null ? "" : req.feedback().trim());
            e.setCompletedOn(req.status() == EnrollmentStatus.Completed ? clock.today(tenantId) : null);
            enrollmentRepository.save(e);
            TrainingEnrollmentDto dto = toEnrollmentDtos(tenantId, List.of(e)).getFirst();
            notifications.notifyEmployee(tenantId, e.getEmployeeId(), NotificationEventType.TrainingEnrollmentChanged,
                "Training record updated", "Your training enrollment is now " + req.status() + ".", "TrainingEnrollment", id.toString());
            auditService.record(tenantId, "TrainingEnrollment", id, "Update", null, dto);
            return dto;
        });
    }

    @Transactional(readOnly = true)
    public Result<List<TrainingEnrollmentDto>> getSessionEnrollments(UUID sessionId) {
        UUID tenantId = TenantContext.requireTenantId();
        return Result.of(sessionRepository.findByIdAndTenantId(sessionId, tenantId), DomainError.notFound("TRN-003", "Session not found."))
            .map(s -> toEnrollmentDtos(tenantId, enrollmentRepository.findAllByTenantIdAndTrainingSessionId(tenantId, sessionId)));
    }

    @Transactional(readOnly = true)
    public List<TrainingEnrollmentDto> getMyEnrollments() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        return me == null ? List.of() : toEnrollmentDtos(tenantId, enrollmentRepository.findAllByTenantIdAndEmployeeId(tenantId, me));
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private static TrainingEnrollment newEnrollment(UUID tenantId, UUID sessionId, UUID employeeId) {
        TrainingEnrollment e = new TrainingEnrollment();
        e.setTenantId(tenantId);
        e.setTrainingSessionId(sessionId);
        e.setEmployeeId(employeeId);
        return e;
    }

    private Result<TrainingEnrollment> findEnrollment(UUID tenantId, UUID id) {
        return Result.of(enrollmentRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("TRN-012", "Enrollment not found."));
    }

    private static TrainingCourseDto toCourseDto(TrainingCourse c) {
        return new TrainingCourseDto(c.getId(), c.getCode(), c.getTitle(), c.getDescription(), c.getCategory(), c.getDurationHours(),
            c.isMandatory(), c.isActive());
    }

    private List<TrainingSessionDto> toSessionDtos(UUID tenantId, List<TrainingSession> sessions) {
        Map<UUID, TrainingCourse> courses = courseRepository.findAllByTenantIdOrderByTitleAsc(tenantId).stream()
            .collect(Collectors.toMap(TrainingCourse::getId, Function.identity()));
        Map<UUID, Long> seats = IdCount.toMap(enrollmentRepository.countSeatsBySession(tenantId, SEAT_HOLDING));
        UUID me = CurrentUser.getEmployeeIdOrNull();
        Map<UUID, TrainingEnrollment> mine = me == null ? Map.of() : enrollmentRepository.findAllByTenantIdAndEmployeeId(tenantId, me).stream()
            .collect(Collectors.toMap(TrainingEnrollment::getTrainingSessionId, Function.identity()));
        return sessions.stream().map(s -> {
            TrainingCourse c = courses.get(s.getTrainingCourseId());
            TrainingEnrollment my = mine.get(s.getId());
            return new TrainingSessionDto(s.getId(), s.getTrainingCourseId(), c == null ? "" : c.getTitle(), c != null && c.isMandatory(),
                s.getStartsAtUtc(), s.getEndsAtUtc(), s.getTrainer(), s.getDeliveryMode(), s.getLocation(), s.getCapacity(),
                seats.getOrDefault(s.getId(), 0L), s.getStatus(), my == null ? null : my.getId(), my == null ? null : my.getStatus());
        }).toList();
    }

    private List<TrainingEnrollmentDto> toEnrollmentDtos(UUID tenantId, List<TrainingEnrollment> rows) {
        Map<UUID, TrainingSession> sessions = sessionRepository.findAllByTenantIdAndIdIn(tenantId,
            rows.stream().map(TrainingEnrollment::getTrainingSessionId).collect(Collectors.toSet())).stream()
            .collect(Collectors.toMap(TrainingSession::getId, Function.identity()));
        Map<UUID, String> courses = courseRepository.findAllByTenantIdOrderByTitleAsc(tenantId).stream()
            .collect(Collectors.toMap(TrainingCourse::getId, TrainingCourse::getTitle));
        Map<UUID, String> names = employees.names(tenantId, rows.stream().map(TrainingEnrollment::getEmployeeId).collect(Collectors.toSet()));
        return rows.stream().map(e -> {
            TrainingSession s = sessions.get(e.getTrainingSessionId());
            return new TrainingEnrollmentDto(e.getId(), e.getTrainingSessionId(), s == null ? "" : courses.getOrDefault(s.getTrainingCourseId(), ""),
                s == null ? null : s.getStartsAtUtc(), e.getEmployeeId(), names.getOrDefault(e.getEmployeeId(), ""), e.getStatus(), e.getScore(),
                e.getFeedback(), e.getCompletedOn());
        }).toList();
    }
}
