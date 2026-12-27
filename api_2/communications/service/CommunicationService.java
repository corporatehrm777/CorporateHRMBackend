package com.hrm.api.communications.service;

import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserContact;
import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.communications.domain.Announcement;
import com.hrm.api.communications.domain.AnnouncementTarget;
import com.hrm.api.communications.domain.CommunicationEnums;
import com.hrm.api.communications.domain.CommunicationEnums.AnnouncementTargetType;
import com.hrm.api.communications.domain.CompanyEvent;
import com.hrm.api.communications.domain.Notification;
import com.hrm.api.communications.domain.NotificationRecipient;
import com.hrm.api.communications.dto.CommunicationDtos.AnnouncementDto;
import com.hrm.api.communications.dto.CommunicationDtos.AnnouncementTargetDto;
import com.hrm.api.communications.dto.CommunicationDtos.AnnouncementTargetInput;
import com.hrm.api.communications.dto.CommunicationDtos.CelebrationItemDto;
import com.hrm.api.communications.dto.CommunicationDtos.CompanyEventDto;
import com.hrm.api.communications.dto.CommunicationDtos.NotificationDto;
import com.hrm.api.communications.dto.CommunicationDtos.NotificationInboxDto;
import com.hrm.api.communications.dto.CommunicationDtos.SaveAnnouncementRequest;
import com.hrm.api.communications.dto.CommunicationDtos.SaveCompanyEventRequest;
import com.hrm.api.communications.repository.AnnouncementRepository;
import com.hrm.api.communications.repository.AnnouncementTargetRepository;
import com.hrm.api.communications.repository.CompanyEventRepository;
import com.hrm.api.communications.repository.NotificationRecipientRepository;
import com.hrm.api.communications.repository.NotificationRepository;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeProfileView;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shared.web.Paging;
import com.hrm.api.tenants.dto.TenantDtos.CompanySettingDto;
import com.hrm.api.tenants.service.TenantQueryService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Announcements, company events, celebrations and the caller's notification inbox (SRS 13, 14). */
@Service
public class CommunicationService {

    private final AnnouncementRepository announcementRepository;
    private final AnnouncementTargetRepository targetRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository recipientRepository;
    private final CompanyEventRepository eventRepository;
    private final NotificationService notifications;
    private final EmployeeDirectory employees;
    private final OrganizationDirectory organization;
    private final UserAccountService users;
    private final TenantQueryService tenants;
    private final AuditService auditService;
    private final TenantClock clock;
    private final HrmProperties.Dashboard dashboardSettings;
    private final Paging paging;

    public CommunicationService(
        AnnouncementRepository announcementRepository,
        AnnouncementTargetRepository targetRepository,
        NotificationRepository notificationRepository,
        NotificationRecipientRepository recipientRepository,
        CompanyEventRepository eventRepository,
        NotificationService notifications,
        EmployeeDirectory employees,
        OrganizationDirectory organization,
        UserAccountService users,
        TenantQueryService tenants,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties,
        Paging paging
    ) {
        this.announcementRepository = announcementRepository;
        this.targetRepository = targetRepository;
        this.notificationRepository = notificationRepository;
        this.recipientRepository = recipientRepository;
        this.eventRepository = eventRepository;
        this.notifications = notifications;
        this.employees = employees;
        this.organization = organization;
        this.users = users;
        this.tenants = tenants;
        this.auditService = auditService;
        this.clock = clock;
        this.dashboardSettings = properties.dashboard();
        this.paging = paging;
    }

    // ---- Announcements -----------------------------------------------------------------------

    /**
     * Active announcements the caller is targeted by. Managers ({@code communications.manage}) can
     * ask for every announcement, including unpublished and expired ones.
     */
    @Transactional(readOnly = true)
    public List<AnnouncementDto> getAnnouncements(boolean includeInactive) {
        UUID tenantId = TenantContext.requireTenantId();
        boolean manager = CurrentUser.hasPermission(PermissionsCatalog.Communications.MANAGE);
        boolean everything = includeInactive && manager;
        EmployeeSummary me = employees.find(tenantId, CurrentUser.getEmployeeIdOrNull()).orElse(null);
        Instant now = clock.now();
        List<Announcement> candidates = (everything
                ? announcementRepository.findByTenantIdOrderByPublishedAtUtcDesc(tenantId)
                : announcementRepository.findByTenantIdAndIsPublishedTrueOrderByPublishedAtUtcDesc(tenantId)).stream()
            .filter(a -> everything || a.getExpiresAtUtc() == null || a.getExpiresAtUtc().isAfter(now))
            .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<AnnouncementTarget>> targets = targetsByAnnouncement(tenantId, candidates);
        TargetNames names = targetNames(tenantId);
        return candidates.stream()
            .filter(a -> manager || me == null || isTargeted(targets.getOrDefault(a.getId(), List.of()), me))
            .map(a -> toAnnouncementDto(a, targets.getOrDefault(a.getId(), List.of()), names))
            .toList();
    }

    /** Module API for dashboards: active announcements targeted at the employee. */
    @Transactional(readOnly = true)
    public List<AnnouncementDto> getAnnouncements() {
        return getAnnouncements(false);
    }

    @Transactional
    public Result<AnnouncementDto> publishAnnouncement(SaveAnnouncementRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID publisherId = CurrentUser.getUserIdOrNull();
        if (publisherId == null) {
            return Result.failure(DomainError.unauthorized("COM-001", "Authenticated user required."));
        }
        Result<List<AnnouncementTargetInput>> targets = validateTargets(tenantId, req.targets());
        if (targets.isFailure()) {
            return targets.propagateFailure();
        }
        Announcement ann = new Announcement();
        ann.setTenantId(tenantId);
        applyAnnouncement(ann, req);
        ann.setPublishedByUserId(publisherId);
        ann.setPublishedAtUtc(clock.now());
        ann.setPublished(true);
        announcementRepository.save(ann);
        List<AnnouncementTarget> saved = saveTargets(tenantId, ann.getId(), targets.getValue());
        notifyAudience(tenantId, ann, saved);
        AnnouncementDto dto = toAnnouncementDto(ann, saved, targetNames(tenantId));
        auditService.record(tenantId, "Announcement", ann.getId(), "Publish", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<AnnouncementDto> updateAnnouncement(UUID id, SaveAnnouncementRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Announcement ann = announcementRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (ann == null) {
            return Result.failure(DomainError.notFound("COM-005", "Announcement not found."));
        }
        Result<List<AnnouncementTargetInput>> targets = validateTargets(tenantId, req.targets());
        if (targets.isFailure()) {
            return targets.propagateFailure();
        }
        TargetNames names = targetNames(tenantId);
        AnnouncementDto before = toAnnouncementDto(ann, targetsByAnnouncement(tenantId, List.of(ann)).getOrDefault(id, List.of()), names);
        applyAnnouncement(ann, req);
        targetRepository.deleteAllForAnnouncement(tenantId, id);
        targetRepository.flush();
        List<AnnouncementTarget> saved = saveTargets(tenantId, id, targets.getValue());
        AnnouncementDto after = toAnnouncementDto(ann, saved, names);
        auditService.record(tenantId, "Announcement", id, "Update", before, after);
        return Result.success(after);
    }

    /** Unpublishes (withdraws) or republishes an announcement; republishing notifies the audience again. */
    @Transactional
    public Result<AnnouncementDto> setPublication(UUID id, boolean publish) {
        UUID tenantId = TenantContext.requireTenantId();
        Announcement ann = announcementRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (ann == null) {
            return Result.failure(DomainError.notFound("COM-005", "Announcement not found."));
        }
        List<AnnouncementTarget> targets = targetsByAnnouncement(tenantId, List.of(ann)).getOrDefault(id, List.of());
        boolean wasPublished = ann.isPublished();
        ann.setPublished(publish);
        if (publish && !wasPublished) {
            ann.setPublishedAtUtc(clock.now());
            notifyAudience(tenantId, ann, targets);
        }
        auditService.record(tenantId, "Announcement", id, publish ? "Publish" : "Unpublish", wasPublished, publish);
        return Result.success(toAnnouncementDto(ann, targets, targetNames(tenantId)));
    }

    private Result<List<AnnouncementTargetInput>> validateTargets(UUID tenantId, List<AnnouncementTargetInput> requested) {
        List<AnnouncementTargetInput> inputs = requested == null || requested.isEmpty()
            ? List.of(new AnnouncementTargetInput(AnnouncementTargetType.Company, null))
            : requested;
        TargetNames names = targetNames(tenantId);
        for (AnnouncementTargetInput input : inputs) {
            boolean valid = switch (input.targetType()) {
                case Company -> input.targetEntityId() == null;
                case Branch -> names.branches().containsKey(input.targetEntityId());
                case Department -> names.departments().containsKey(input.targetEntityId());
                case Designation -> names.designations().containsKey(input.targetEntityId());
                case Employee -> input.targetEntityId() != null && employees.employeeExists(tenantId, input.targetEntityId());
            };
            if (!valid) {
                return Result.failure(DomainError.validation("COM-006",
                    "Announcement target " + input.targetType() + " is not valid for this company."));
            }
        }
        return Result.success(inputs);
    }

    private List<AnnouncementTarget> saveTargets(UUID tenantId, UUID announcementId, List<AnnouncementTargetInput> inputs) {
        List<AnnouncementTarget> targets = new ArrayList<>();
        for (AnnouncementTargetInput input : inputs) {
            AnnouncementTarget target = new AnnouncementTarget();
            target.setTenantId(tenantId);
            target.setAnnouncementId(announcementId);
            target.setTargetType(input.targetType());
            target.setTargetEntityId(input.targetEntityId());
            targets.add(target);
        }
        return targetRepository.saveAll(targets);
    }

    private void notifyAudience(UUID tenantId, Announcement ann, List<AnnouncementTarget> targets) {
        Set<UUID> targetedEmployees = employees.listAll(tenantId).stream()
            .filter(e -> isTargeted(targets, e)).map(EmployeeSummary::id).collect(Collectors.toCollection(HashSet::new));
        boolean companyWide = targets.stream().anyMatch(t -> t.getTargetType() == AnnouncementTargetType.Company);
        List<UserContact> recipients = users.contactsForTenant(tenantId).stream()
            .filter(u -> u.employeeId() == null ? companyWide : targetedEmployees.contains(u.employeeId()))
            .toList();
        CommunicationEnums.NotificationEventType type = ann.getPriority() == CommunicationEnums.AnnouncementPriority.Urgent
            ? CommunicationEnums.NotificationEventType.HrUpdate : CommunicationEnums.NotificationEventType.Announcement;
        notifications.dispatch(tenantId, recipients, type, ann.getTitle(), ann.getBody(), "Announcement", ann.getId().toString());
    }

    private static void applyAnnouncement(Announcement ann, SaveAnnouncementRequest req) {
        ann.setTitle(req.title().trim());
        ann.setBody(req.body().trim());
        ann.setPriority(req.priority());
        ann.setExpiresAtUtc(req.expiresAtUtc());
    }

    private Map<UUID, List<AnnouncementTarget>> targetsByAnnouncement(UUID tenantId, List<Announcement> announcements) {
        return targetRepository.findByTenantIdAndAnnouncementIdIn(tenantId, announcements.stream().map(Announcement::getId).toList())
            .stream().collect(Collectors.groupingBy(AnnouncementTarget::getAnnouncementId));
    }

    // ---- Notification inbox ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public NotificationInboxDto getMyNotifications(int page, Integer pageSize) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID userId = CurrentUser.getUserIdOrNull();
        if (userId == null) {
            return new NotificationInboxDto(List.of(), 1, pageSize == null ? paging.defaultPageSize() : pageSize, 0, 0);
        }
        Page<NotificationRecipient> inbox = recipientRepository.findByTenantIdAndUserIdAndInAppTrue(tenantId, userId,
            paging.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAtUtc")));
        Map<UUID, Notification> byId = inbox.isEmpty() ? Map.of() : notificationRepository
            .findByTenantIdAndIdIn(tenantId, inbox.getContent().stream().map(NotificationRecipient::getNotificationId).distinct().toList()).stream()
            .collect(Collectors.toMap(Notification::getId, n -> n));
        List<NotificationDto> items = inbox.getContent().stream().filter(r -> byId.containsKey(r.getNotificationId())).map(r -> {
            Notification n = byId.get(r.getNotificationId());
            return new NotificationDto(r.getId(), n.getId(), n.getEventType(), n.getTitle(), n.getMessage(),
                n.getReferenceEntity(), n.getReferenceId(), r.isRead(), n.getCreatedAtUtc());
        }).toList();
        long unread = recipientRepository.countByTenantIdAndUserIdAndInAppTrueAndIsReadFalse(tenantId, userId);
        return new NotificationInboxDto(items, inbox.getNumber() + 1, inbox.getSize(), inbox.getTotalElements(), unread);
    }

    @Transactional
    public Result<Void> markNotificationRead(UUID recipientId) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID userId = CurrentUser.getUserIdOrNull();
        if (userId == null) {
            return Result.failure(DomainError.unauthorized("COM-002", "Authenticated user required."));
        }
        NotificationRecipient recipient = recipientRepository.findByIdAndTenantIdAndUserId(recipientId, tenantId, userId).orElse(null);
        if (recipient == null) {
            return Result.failure(DomainError.notFound("COM-003", "Notification not found."));
        }
        recipient.setRead(true);
        recipient.setReadAtUtc(clock.now());
        return Result.ok();
    }

    @Transactional
    public Result<Void> markAllNotificationsRead() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID userId = CurrentUser.getUserIdOrNull();
        if (userId == null) {
            return Result.failure(DomainError.unauthorized("COM-002", "Authenticated user required."));
        }
        recipientRepository.markAllRead(tenantId, userId, clock.now());
        return Result.ok();
    }

    // ---- Company events ----------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CompanyEventDto> getEvents() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, String> branchNames = organization.branchNames(tenantId);
        return eventRepository.findByTenantIdOrderByEventDateAsc(tenantId).stream().map(e -> toEventDto(e, branchNames)).toList();
    }

    @Transactional
    public Result<CompanyEventDto> createEvent(SaveCompanyEventRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (req.branchId() != null && !organization.branchExists(tenantId, req.branchId())) {
            return Result.failure(DomainError.notFound("COM-004", "Selected branch not found."));
        }
        CompanyEvent event = new CompanyEvent();
        event.setTenantId(tenantId);
        applyEvent(event, req);
        eventRepository.save(event);
        CompanyEventDto dto = toEventDto(event, organization.branchNames(tenantId));
        auditService.record(tenantId, "CompanyEvent", event.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<CompanyEventDto> updateEvent(UUID id, SaveCompanyEventRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        CompanyEvent event = eventRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (event == null) {
            return Result.failure(DomainError.notFound("COM-007", "Company event not found."));
        }
        if (req.branchId() != null && !organization.branchExists(tenantId, req.branchId())) {
            return Result.failure(DomainError.notFound("COM-004", "Selected branch not found."));
        }
        Map<UUID, String> branchNames = organization.branchNames(tenantId);
        CompanyEventDto before = toEventDto(event, branchNames);
        applyEvent(event, req);
        CompanyEventDto after = toEventDto(event, branchNames);
        auditService.record(tenantId, "CompanyEvent", id, "Update", before, after);
        return Result.success(after);
    }

    @Transactional
    public Result<Void> deleteEvent(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        CompanyEvent event = eventRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (event == null) {
            return Result.failure(DomainError.notFound("COM-007", "Company event not found."));
        }
        CompanyEventDto before = toEventDto(event, organization.branchNames(tenantId));
        eventRepository.delete(event);
        auditService.record(tenantId, "CompanyEvent", id, "Delete", before, null);
        return Result.ok();
    }

    private static void applyEvent(CompanyEvent event, SaveCompanyEventRequest req) {
        event.setTitle(req.title().trim());
        event.setDescription(req.description() != null ? req.description().trim() : "");
        event.setEventDate(req.eventDate());
        event.setBranchId(req.branchId());
        event.setLocation(req.location().trim());
        event.setCategory(req.category() != null && !req.category().isBlank() ? req.category().trim() : "CompanyEvent");
    }

    // ---- Celebrations ------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CelebrationItemDto> getCelebrations(Integer daysAhead, UUID branchId, UUID departmentId) {
        return getCelebrationsForTenant(TenantContext.requireTenantId(), daysAhead, branchId, departmentId);
    }

    /**
     * Upcoming birthdays and work anniversaries (SRS 14). Visibility follows the company switches
     * and each employee's own privacy choice; HR ({@code employees.read.all}) always sees them.
     */
    @Transactional(readOnly = true)
    public List<CelebrationItemDto> getCelebrationsForTenant(UUID tenantId, Integer daysAhead, UUID branchId, UUID departmentId) {
        int window = Math.max(1, Math.min(daysAhead != null ? daysAhead : dashboardSettings.celebrationsDaysAhead(), 365));
        LocalDate today = clock.today(tenantId);
        LocalDate horizon = today.plusDays(window);
        boolean canViewAll = CurrentUser.hasPermission(PermissionsCatalog.Employees.READ_ALL);
        CompanySettingDto company = tenants.settingsFor(tenantId);
        boolean birthdaysVisible = canViewAll || company.enableBirthdayVisibility();
        boolean anniversariesVisible = canViewAll || company.enableWorkAnniversaryVisibility();
        Map<UUID, String> branchNames = organization.branchNames(tenantId);
        Map<UUID, String> deptNames = organization.departmentNames(tenantId);

        List<CelebrationItemDto> items = new ArrayList<>();
        for (EmployeeProfileView p : employees.profiles(tenantId, branchId, departmentId)) {
            String branch = branchNames.getOrDefault(p.branchId(), "");
            String dept = deptNames.getOrDefault(p.departmentId(), "");
            if (birthdaysVisible && p.dateOfBirth() != null && (canViewAll || p.showBirthdayToPeers())) {
                LocalDate next = nextOccurrence(p.dateOfBirth(), today);
                if (!next.isAfter(horizon)) {
                    items.add(new CelebrationItemDto(p.id(), p.employeeCode(), p.fullName(), branch, dept, "Birthday", next, null));
                }
            }
            if (anniversariesVisible && p.joiningDate() != null && (canViewAll || p.showAnniversaryToPeers())) {
                LocalDate next = nextOccurrence(p.joiningDate(), today);
                int years = next.getYear() - p.joiningDate().getYear();
                if (years >= 1 && !next.isAfter(horizon)) {
                    items.add(new CelebrationItemDto(p.id(), p.employeeCode(), p.fullName(), branch, dept, "WorkAnniversary", next, years));
                }
            }
        }
        items.sort(Comparator.comparing(CelebrationItemDto::upcomingDate).thenComparing(CelebrationItemDto::fullName));
        return items;
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private static boolean isTargeted(List<AnnouncementTarget> targets, EmployeeSummary e) {
        if (targets.isEmpty()) {
            return true;
        }
        return targets.stream().anyMatch(t -> switch (t.getTargetType()) {
            case Company -> true;
            case Branch -> e.branchId().equals(t.getTargetEntityId());
            case Department -> e.departmentId().equals(t.getTargetEntityId());
            case Designation -> e.designationId().equals(t.getTargetEntityId());
            case Employee -> e.id().equals(t.getTargetEntityId());
        });
    }

    private record TargetNames(Map<UUID, String> branches, Map<UUID, String> departments, Map<UUID, String> designations) {}

    private TargetNames targetNames(UUID tenantId) {
        return new TargetNames(organization.branchNames(tenantId), organization.departmentNames(tenantId),
            organization.designationTitles(tenantId));
    }

    static LocalDate nextOccurrence(LocalDate original, LocalDate today) {
        LocalDate candidate = sameDayIn(original, today.getYear());
        return candidate.isBefore(today) ? sameDayIn(original, today.getYear() + 1) : candidate;
    }

    private static LocalDate sameDayIn(LocalDate original, int year) {
        int day = Math.min(original.getDayOfMonth(), original.getMonth().length(Year.isLeap(year)));
        return LocalDate.of(year, original.getMonthValue(), day);
    }

    private AnnouncementDto toAnnouncementDto(Announcement a, List<AnnouncementTarget> targets, TargetNames names) {
        Map<UUID, String> employeeNames = employees.names(a.getTenantId(), targets.stream()
            .filter(t -> t.getTargetType() == AnnouncementTargetType.Employee).map(AnnouncementTarget::getTargetEntityId).toList());
        List<AnnouncementTargetDto> targetDtos = targets.stream().map(t -> new AnnouncementTargetDto(t.getTargetType(), t.getTargetEntityId(),
            switch (t.getTargetType()) {
                case Company -> "Company-wide";
                case Branch -> names.branches().getOrDefault(t.getTargetEntityId(), "");
                case Department -> names.departments().getOrDefault(t.getTargetEntityId(), "");
                case Designation -> names.designations().getOrDefault(t.getTargetEntityId(), "");
                case Employee -> employeeNames.getOrDefault(t.getTargetEntityId(), "");
            })).toList();
        return new AnnouncementDto(a.getId(), a.getTitle(), a.getBody(), a.getPriority(), a.getPublishedAtUtc(),
            a.getExpiresAtUtc(), a.isPublished(), targetDtos);
    }

    private static CompanyEventDto toEventDto(CompanyEvent e, Map<UUID, String> branchNames) {
        return new CompanyEventDto(e.getId(), e.getTitle(), e.getDescription(), e.getEventDate(), e.getBranchId(),
            e.getBranchId() != null ? branchNames.getOrDefault(e.getBranchId(), "") : null,
            e.getLocation(), e.getCategory());
    }
}
