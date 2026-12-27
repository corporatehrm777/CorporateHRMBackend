package com.hrm.api.recruitment.service;

import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.dto.EmployeeDtos.OnboardEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.OnboardingResultDto;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.onboarding.service.OnboardingService;
import com.hrm.api.recruitment.domain.ApplicationStageChange;
import com.hrm.api.recruitment.domain.Candidate;
import com.hrm.api.recruitment.domain.Interview;
import com.hrm.api.recruitment.domain.JobApplication;
import com.hrm.api.recruitment.domain.JobOpening;
import com.hrm.api.recruitment.domain.RecruitmentEnums.ApplicationStage;
import com.hrm.api.recruitment.domain.RecruitmentEnums.OfferStatus;
import com.hrm.api.recruitment.domain.RecruitmentEnums.OpeningStatus;
import com.hrm.api.recruitment.dto.RecruitmentDtos.ApplicationStageChangeDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.CreateJobApplicationRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.InterviewDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.InterviewFeedbackRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.JobApplicationDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.MoveApplicationStageRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.SaveOfferRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.ScheduleInterviewRequest;
import com.hrm.api.recruitment.repository.ApplicationStageChangeRepository;
import com.hrm.api.recruitment.repository.CandidateRepository;
import com.hrm.api.recruitment.repository.InterviewRepository;
import com.hrm.api.recruitment.repository.JobApplicationRepository;
import com.hrm.api.recruitment.repository.JobOpeningRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.domain.StatusFlow;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hiring pipeline: applications move Applied -> Screening -> Interview -> Offer -> Hired; any open stage
 * can end in Rejected or Withdrawn. Hiring runs the onboarding transaction and fills the opening.
 */
@Service
public class HiringPipelineService {

    private static final StatusFlow<ApplicationStage> FLOW = StatusFlow.of(ApplicationStage.class)
        .allow(ApplicationStage.Applied, ApplicationStage.Screening, ApplicationStage.Rejected, ApplicationStage.Withdrawn)
        .allow(ApplicationStage.Screening, ApplicationStage.Interview, ApplicationStage.Rejected, ApplicationStage.Withdrawn)
        .allow(ApplicationStage.Interview, ApplicationStage.Offer, ApplicationStage.Rejected, ApplicationStage.Withdrawn)
        .allow(ApplicationStage.Offer, ApplicationStage.Hired, ApplicationStage.Rejected, ApplicationStage.Withdrawn)
        .build();

    private static final Set<OpeningStatus> ACCEPTING = Set.of(OpeningStatus.Open, OpeningStatus.OnHold);

    private final JobApplicationRepository applicationRepository;
    private final JobOpeningRepository openingRepository;
    private final CandidateRepository candidateRepository;
    private final ApplicationStageChangeRepository historyRepository;
    private final InterviewRepository interviewRepository;
    private final EmployeeDirectory employees;
    private final OnboardingService onboarding;
    private final UserAccountService users;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final TenantClock clock;
    private final int listLimit;

    public HiringPipelineService(
        JobApplicationRepository applicationRepository,
        JobOpeningRepository openingRepository,
        CandidateRepository candidateRepository,
        ApplicationStageChangeRepository historyRepository,
        InterviewRepository interviewRepository,
        EmployeeDirectory employees,
        OnboardingService onboarding,
        UserAccountService users,
        NotificationService notifications,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.applicationRepository = applicationRepository;
        this.openingRepository = openingRepository;
        this.candidateRepository = candidateRepository;
        this.historyRepository = historyRepository;
        this.interviewRepository = interviewRepository;
        this.employees = employees;
        this.onboarding = onboarding;
        this.users = users;
        this.notifications = notifications;
        this.auditService = auditService;
        this.clock = clock;
        this.listLimit = properties.limits().workflowListLimit();
    }

    // ---- Applications ------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<JobApplicationDto> getApplications(UUID openingId) {
        UUID tenantId = TenantContext.requireTenantId();
        List<JobApplication> rows = openingId == null
            ? applicationRepository.findAllByTenantIdOrderByAppliedOnDesc(tenantId)
            : applicationRepository.findAllByTenantIdAndJobOpeningIdOrderByAppliedOnDesc(tenantId, openingId);
        return toDtos(tenantId, rows);
    }

    @Transactional
    public Result<JobApplicationDto> createApplication(CreateJobApplicationRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        JobOpening opening = openingRepository.findByIdAndTenantId(req.jobOpeningId(), tenantId).orElse(null);
        if (opening == null || !ACCEPTING.contains(opening.getStatus())) {
            return Result.failure(DomainError.validation("REC-010", "The opening is not accepting applications."));
        }
        if (candidateRepository.findByIdAndTenantId(req.candidateId(), tenantId).isEmpty()) {
            return Result.failure(DomainError.notFound("REC-011", "Candidate not found."));
        }
        if (applicationRepository.existsByTenantIdAndJobOpeningIdAndCandidateId(tenantId, req.jobOpeningId(), req.candidateId())) {
            return Result.failure(DomainError.conflict("REC-012", "The candidate already applied to this opening."));
        }
        JobApplication app = new JobApplication();
        app.setTenantId(tenantId);
        app.setJobOpeningId(opening.getId());
        app.setCandidateId(req.candidateId());
        app.setAppliedOn(clock.today(tenantId));
        applicationRepository.save(app);
        recordStage(tenantId, app, null, ApplicationStage.Applied, "Application created");
        JobApplicationDto dto = toDtos(tenantId, List.of(app)).getFirst();
        auditService.record(tenantId, "JobApplication", app.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<JobApplicationDto> moveStage(UUID id, MoveApplicationStageRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (req.stage() == ApplicationStage.Hired) {
            return Result.failure(DomainError.validation("REC-013", "Use the hire action to complete onboarding."));
        }
        return findApplication(tenantId, id)
            .flatMap(app -> FLOW.check(app.getStage(), req.stage(), "REC-014").map(ok -> app))
            .map(app -> {
                ApplicationStage from = app.getStage();
                app.setStage(req.stage());
                if (req.stage() == ApplicationStage.Rejected) {
                    app.setRejectionReason(req.notes());
                }
                applicationRepository.save(app);
                recordStage(tenantId, app, from, req.stage(), req.notes());
                notifyHiringManager(tenantId, app, req.stage());
                return toDtos(tenantId, List.of(app)).getFirst();
            });
    }

    @Transactional
    public Result<JobApplicationDto> saveOffer(UUID id, SaveOfferRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findApplication(tenantId, id)
            .flatMap(app -> Result.unless(app.getStage() != ApplicationStage.Offer,
                DomainError.validation("REC-015", "Move the application to the Offer stage first.")).map(ok -> app))
            .map(app -> {
                app.setOfferStatus(req.offerStatus());
                app.setOfferedAnnualCtc(req.offeredAnnualCtc().setScale(2, RoundingMode.HALF_UP));
                app.setOfferedJoiningDate(req.offeredJoiningDate());
                applicationRepository.save(app);
                JobApplicationDto dto = toDtos(tenantId, List.of(app)).getFirst();
                auditService.record(tenantId, "JobApplication", id, "Offer", null, dto);
                return dto;
            });
    }

    /** Accepted offer -> employee profile, optional login and leave balances in one transaction. */
    @Transactional
    public Result<JobApplicationDto> hire(UUID id, OnboardEmployeeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (!CurrentUser.hasPermission(PermissionsCatalog.Employees.MANAGE_ONBOARDING)) {
            return Result.failure(DomainError.forbidden("REC-016", "Onboarding permission is required to hire."));
        }
        return findApplication(tenantId, id)
            .flatMap(app -> FLOW.check(app.getStage(), ApplicationStage.Hired, "REC-017").map(ok -> app))
            .flatMap(app -> Result.unless(app.getOfferStatus() != OfferStatus.Accepted,
                DomainError.validation("REC-018", "The offer must be accepted before hiring.")).map(ok -> app))
            .flatMap(app -> onboarding.onboard(req).map(result -> completeHire(tenantId, app, result)));
    }

    private JobApplicationDto completeHire(UUID tenantId, JobApplication app, OnboardingResultDto result) {
        app.setHiredEmployeeId(result.employee().id());
        app.setStage(ApplicationStage.Hired);
        applicationRepository.save(app);
        recordStage(tenantId, app, ApplicationStage.Offer, ApplicationStage.Hired, "Hired as " + result.employee().employeeCode());
        openingRepository.findByIdAndTenantId(app.getJobOpeningId(), tenantId).ifPresent(opening -> {
            long hired = applicationRepository.countByTenantIdAndJobOpeningIdAndStage(tenantId, opening.getId(), ApplicationStage.Hired);
            if (hired >= opening.getPositions()) {
                opening.setStatus(OpeningStatus.Filled);
                openingRepository.save(opening);
            }
        });
        JobApplicationDto dto = toDtos(tenantId, List.of(app)).getFirst();
        auditService.record(tenantId, "JobApplication", app.getId(), "Hire", null, dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public Result<List<ApplicationStageChangeDto>> getHistory(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return findApplication(tenantId, id).map(app -> {
            List<ApplicationStageChange> rows = historyRepository.findAllByTenantIdAndJobApplicationIdOrderByChangedAtUtcAsc(tenantId, id);
            Map<UUID, String> names = users.displayNames(rows.stream().map(ApplicationStageChange::getChangedByUserId).filter(Objects::nonNull).toList());
            return rows.stream().map(r -> new ApplicationStageChangeDto(r.getId(), r.getFromStage(), r.getToStage(),
                r.getChangedByUserId() == null ? "" : names.getOrDefault(r.getChangedByUserId(), ""), r.getChangedAtUtc(), r.getNotes())).toList();
        });
    }

    // ---- Interviews --------------------------------------------------------------------------

    /** Recruiters see every interview; interviewers see the ones assigned to them. */
    @Transactional(readOnly = true)
    public List<InterviewDto> getInterviews() {
        UUID tenantId = TenantContext.requireTenantId();
        PageRequest page = PageRequest.of(0, listLimit);
        if (CurrentUser.hasPermission(PermissionsCatalog.Recruitment.READ)) {
            return toInterviewDtos(tenantId, interviewRepository.findAllByTenantIdOrderByScheduledAtUtcDesc(tenantId, page));
        }
        UUID me = CurrentUser.getEmployeeIdOrNull();
        return me == null ? List.of()
            : toInterviewDtos(tenantId, interviewRepository.findAllByTenantIdAndInterviewerEmployeeIdOrderByScheduledAtUtcDesc(tenantId, me, page));
    }

    @Transactional
    public Result<InterviewDto> scheduleInterview(ScheduleInterviewRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        JobApplication app = applicationRepository.findByIdAndTenantId(req.jobApplicationId(), tenantId).orElse(null);
        if (app == null || FLOW.isTerminal(app.getStage())) {
            return Result.failure(DomainError.validation("REC-019", "Interviews can only be scheduled for open applications."));
        }
        if (!employees.employeeExists(tenantId, req.interviewerEmployeeId())) {
            return Result.failure(DomainError.notFound("REC-020", "Interviewer not found."));
        }
        Interview interview = new Interview();
        interview.setTenantId(tenantId);
        interview.setJobApplicationId(app.getId());
        interview.setRoundName(req.roundName().trim());
        interview.setScheduledAtUtc(req.scheduledAtUtc());
        interview.setDurationMinutes(req.durationMinutes());
        interview.setMode(req.mode());
        interview.setLocation(req.location() == null ? "" : req.location().trim());
        interview.setInterviewerEmployeeId(req.interviewerEmployeeId());
        interviewRepository.save(interview);
        InterviewDto dto = toInterviewDtos(tenantId, List.of(interview)).getFirst();
        notifications.notifyEmployee(tenantId, req.interviewerEmployeeId(), NotificationEventType.InterviewScheduled,
            "Interview scheduled: " + dto.candidateName(), dto.roundName() + " for " + dto.openingTitle() + ".", "Interview", interview.getId().toString());
        auditService.record(tenantId, "Interview", interview.getId(), "Schedule", null, dto);
        return Result.success(dto);
    }

    /** The assigned interviewer or a recruiter records the outcome. */
    @Transactional
    public Result<InterviewDto> recordFeedback(UUID id, InterviewFeedbackRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Interview interview = interviewRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        boolean allowed = interview != null && (CurrentUser.hasPermission(PermissionsCatalog.Recruitment.MANAGE)
            || interview.getInterviewerEmployeeId().equals(CurrentUser.getEmployeeIdOrNull()));
        if (!allowed) {
            return Result.failure(DomainError.notFound("REC-021", "Interview not found."));
        }
        interview.setResult(req.result());
        interview.setRating(req.rating());
        interview.setFeedback(req.feedback() == null ? "" : req.feedback().trim());
        interviewRepository.save(interview);
        InterviewDto dto = toInterviewDtos(tenantId, List.of(interview)).getFirst();
        auditService.record(tenantId, "Interview", id, "Feedback", null, dto);
        return Result.success(dto);
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private Result<JobApplication> findApplication(UUID tenantId, UUID id) {
        return Result.of(applicationRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("REC-022", "Application not found."));
    }

    private void recordStage(UUID tenantId, JobApplication app, ApplicationStage from, ApplicationStage to, String notes) {
        ApplicationStageChange change = new ApplicationStageChange();
        change.setTenantId(tenantId);
        change.setJobApplicationId(app.getId());
        change.setFromStage(from);
        change.setToStage(to);
        change.setChangedByUserId(CurrentUser.getUserIdOrNull());
        change.setChangedAtUtc(clock.now());
        change.setNotes(notes == null ? "" : notes.trim());
        historyRepository.save(change);
    }

    private void notifyHiringManager(UUID tenantId, JobApplication app, ApplicationStage stage) {
        openingRepository.findByIdAndTenantId(app.getJobOpeningId(), tenantId)
            .filter(o -> o.getHiringManagerEmployeeId() != null)
            .ifPresent(o -> notifications.notifyEmployee(tenantId, o.getHiringManagerEmployeeId(), NotificationEventType.ApplicationStageChanged,
                "Candidate moved to " + stage, "An application for " + o.getTitle() + " is now in " + stage + ".",
                "JobApplication", app.getId().toString()));
    }

    private List<JobApplicationDto> toDtos(UUID tenantId, List<JobApplication> rows) {
        Map<UUID, JobOpening> openings = openingRepository.findAllByTenantIdAndIdIn(tenantId,
            rows.stream().map(JobApplication::getJobOpeningId).collect(Collectors.toSet())).stream()
            .collect(Collectors.toMap(JobOpening::getId, Function.identity()));
        Map<UUID, Candidate> candidates = candidateRepository.findAllByTenantIdAndIdIn(tenantId,
            rows.stream().map(JobApplication::getCandidateId).collect(Collectors.toSet())).stream()
            .collect(Collectors.toMap(Candidate::getId, Function.identity()));
        return rows.stream().map(a -> {
            JobOpening o = openings.get(a.getJobOpeningId());
            Candidate c = candidates.get(a.getCandidateId());
            return new JobApplicationDto(a.getId(), a.getJobOpeningId(), o == null ? "" : o.getTitle(), a.getCandidateId(),
                c == null ? "" : c.getFullName(), c == null ? "" : c.getEmail(), a.getStage(), a.getAppliedOn(), a.getOfferStatus(),
                a.getOfferedAnnualCtc(), a.getOfferedJoiningDate(), a.getRejectionReason(), a.getHiredEmployeeId());
        }).toList();
    }

    private List<InterviewDto> toInterviewDtos(UUID tenantId, List<Interview> rows) {
        Map<UUID, JobApplicationDto> apps = toDtos(tenantId, applicationRepository.findAllByTenantIdAndIdIn(tenantId,
            rows.stream().map(Interview::getJobApplicationId).collect(Collectors.toSet()))).stream()
            .collect(Collectors.toMap(JobApplicationDto::id, Function.identity()));
        Map<UUID, String> interviewers = employees.names(tenantId, rows.stream().map(Interview::getInterviewerEmployeeId).collect(Collectors.toSet()));
        return rows.stream().map(i -> {
            JobApplicationDto a = apps.get(i.getJobApplicationId());
            return new InterviewDto(i.getId(), i.getJobApplicationId(), a == null ? "" : a.candidateName(), a == null ? "" : a.openingTitle(),
                i.getRoundName(), i.getScheduledAtUtc(), i.getDurationMinutes(), i.getMode(), i.getLocation(), i.getInterviewerEmployeeId(),
                interviewers.getOrDefault(i.getInterviewerEmployeeId(), ""), i.getResult(), i.getRating(), i.getFeedback());
        }).toList();
    }
}
