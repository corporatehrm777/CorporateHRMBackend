package com.hrm.api.helpdesk.service;

import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserContact;
import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.helpdesk.domain.HelpdeskCategory;
import com.hrm.api.helpdesk.domain.HelpdeskComment;
import com.hrm.api.helpdesk.domain.HelpdeskEnums.TicketStatus;
import com.hrm.api.helpdesk.domain.HelpdeskTicket;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.AddCommentRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.AssignTicketRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.ChangeTicketStatusRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskAgentDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskCategoryDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskCommentDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskTicketDetailDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskTicketDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.RaiseTicketRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.SaveHelpdeskCategoryRequest;
import com.hrm.api.helpdesk.repository.HelpdeskCategoryRepository;
import com.hrm.api.helpdesk.repository.HelpdeskCommentRepository;
import com.hrm.api.helpdesk.repository.HelpdeskTicketRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.domain.StatusFlow;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog.Helpdesk;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Employee helpdesk: tickets with a category service level, agent assignment, public replies and internal
 * notes. Requesters see their own tickets; agents work the whole queue.
 */
@Service
public class HelpdeskService {

    private static final StatusFlow<TicketStatus> AGENT_FLOW = StatusFlow.of(TicketStatus.class)
        .allow(TicketStatus.Open, TicketStatus.InProgress, TicketStatus.WaitingOnEmployee, TicketStatus.Resolved, TicketStatus.Closed)
        .allow(TicketStatus.InProgress, TicketStatus.WaitingOnEmployee, TicketStatus.Resolved)
        .allow(TicketStatus.WaitingOnEmployee, TicketStatus.InProgress, TicketStatus.Resolved)
        .allow(TicketStatus.Resolved, TicketStatus.InProgress, TicketStatus.Closed)
        .build();
    /** A requester may only confirm (close) or reopen a resolved ticket. */
    private static final StatusFlow<TicketStatus> REQUESTER_FLOW = StatusFlow.of(TicketStatus.class)
        .allow(TicketStatus.Resolved, TicketStatus.InProgress, TicketStatus.Closed)
        .build();
    private static final Set<TicketStatus> OPEN = Set.of(TicketStatus.Open, TicketStatus.InProgress, TicketStatus.WaitingOnEmployee);

    private final HelpdeskCategoryRepository categoryRepository;
    private final HelpdeskTicketRepository ticketRepository;
    private final HelpdeskCommentRepository commentRepository;
    private final EmployeeDirectory employees;
    private final UserAccountService users;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final TenantClock clock;
    private final int listLimit;

    public HelpdeskService(
        HelpdeskCategoryRepository categoryRepository,
        HelpdeskTicketRepository ticketRepository,
        HelpdeskCommentRepository commentRepository,
        EmployeeDirectory employees,
        UserAccountService users,
        NotificationService notifications,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.categoryRepository = categoryRepository;
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.employees = employees;
        this.users = users;
        this.notifications = notifications;
        this.auditService = auditService;
        this.clock = clock;
        this.listLimit = properties.limits().workflowListLimit();
    }

    // ---- Categories --------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<HelpdeskCategoryDto> getCategories() {
        UUID tenantId = TenantContext.requireTenantId();
        return categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream().map(HelpdeskService::toCategoryDto).toList();
    }

    @Transactional
    public Result<HelpdeskCategoryDto> saveCategory(UUID id, SaveHelpdeskCategoryRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<HelpdeskCategory> target = id == null ? Result.success(newCategory(tenantId))
            : Result.of(categoryRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("HLP-001", "Helpdesk category not found."));
        return target.flatMap(category -> {
            String code = req.code().trim().toUpperCase(Locale.ROOT);
            if (categoryRepository.existsByTenantIdAndCodeIgnoreCaseAndIdNot(tenantId, code, category.getId())) {
                return Result.failure(DomainError.conflict("HLP-002", "A helpdesk category with code " + code + " already exists."));
            }
            category.setCode(code);
            category.setName(req.name().trim());
            category.setSlaHours(req.slaHours());
            category.setActive(req.isActive());
            categoryRepository.save(category);
            HelpdeskCategoryDto dto = toCategoryDto(category);
            auditService.record(tenantId, "HelpdeskCategory", category.getId(), id == null ? "Create" : "Update", null, dto);
            return Result.success(dto);
        });
    }

    private static HelpdeskCategory newCategory(UUID tenantId) {
        HelpdeskCategory category = new HelpdeskCategory();
        category.setTenantId(tenantId);
        return category;
    }

    @Transactional(readOnly = true)
    public List<HelpdeskAgentDto> getAgents() {
        UUID tenantId = TenantContext.requireTenantId();
        return agents(tenantId).stream().map(u -> new HelpdeskAgentDto(u.userId(), u.fullName())).toList();
    }

    // ---- Tickets -----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<HelpdeskTicketDto> getTickets() {
        UUID tenantId = TenantContext.requireTenantId();
        PageRequest page = PageRequest.of(0, listLimit);
        if (isAgent()) {
            return toDtos(tenantId, ticketRepository.findAllByTenantIdOrderByCreatedAtUtcDesc(tenantId, page));
        }
        UUID me = CurrentUser.getEmployeeIdOrNull();
        return me == null ? List.of() : toDtos(tenantId, ticketRepository.findAllByTenantIdAndRequesterEmployeeIdOrderByCreatedAtUtcDesc(tenantId, me, page));
    }

    @Transactional
    public Result<HelpdeskTicketDto> raise(RaiseTicketRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        if (me == null) {
            return Result.failure(DomainError.forbidden("HLP-003", "Only users linked to an employee profile can raise tickets."));
        }
        HelpdeskCategory category = categoryRepository.findByIdAndTenantId(req.helpdeskCategoryId(), tenantId).orElse(null);
        if (category == null || !category.isActive()) {
            return Result.failure(DomainError.notFound("HLP-004", "Active helpdesk category not found."));
        }
        Instant now = clock.now();
        HelpdeskTicket ticket = new HelpdeskTicket();
        ticket.setTenantId(tenantId);
        ticket.setTicketNumber(ticketRepository.maxTicketNumber(tenantId) + 1);
        ticket.setRequesterEmployeeId(me);
        ticket.setHelpdeskCategoryId(category.getId());
        ticket.setSubject(req.subject().trim());
        ticket.setDescription(req.description().trim());
        ticket.setPriority(req.priority());
        ticket.setDueAtUtc(now.plus(Duration.ofHours(category.getSlaHours())));
        ticketRepository.save(ticket);
        notifications.notifyPermissionHolders(tenantId, Helpdesk.AGENT, NotificationEventType.HelpdeskTicketUpdated,
            "New helpdesk ticket #" + ticket.getTicketNumber(), ticket.getSubject(), "HelpdeskTicket", ticket.getId().toString());
        HelpdeskTicketDto dto = toDtos(tenantId, List.of(ticket)).getFirst();
        auditService.record(tenantId, "HelpdeskTicket", ticket.getId(), "Raise", null, dto);
        return Result.success(dto);
    }

    @Transactional(readOnly = true)
    public Result<HelpdeskTicketDetailDto> getTicket(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return visibleTicket(tenantId, id).map(ticket -> detail(tenantId, ticket));
    }

    @Transactional
    public Result<HelpdeskTicketDetailDto> addComment(UUID id, AddCommentRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        boolean agent = isAgent();
        if (req.isInternal() && !agent) {
            return Result.failure(DomainError.forbidden("HLP-005", "Only helpdesk agents can add internal notes."));
        }
        return visibleTicket(tenantId, id)
            .flatMap(t -> Result.unless(t.getStatus() == TicketStatus.Closed, DomainError.conflict("HLP-006", "The ticket is closed.")).map(ok -> t))
            .map(ticket -> {
                HelpdeskComment comment = new HelpdeskComment();
                comment.setTenantId(tenantId);
                comment.setHelpdeskTicketId(ticket.getId());
                comment.setAuthorUserId(CurrentUser.getUserIdOrNull());
                comment.setBody(req.body().trim());
                comment.setInternal(req.isInternal());
                comment.setPostedAtUtc(clock.now());
                commentRepository.save(comment);
                boolean byRequester = ticket.getRequesterEmployeeId().equals(CurrentUser.getEmployeeIdOrNull());
                if (byRequester && ticket.getStatus() == TicketStatus.WaitingOnEmployee) {
                    ticket.setStatus(TicketStatus.InProgress);
                    ticketRepository.save(ticket);
                }
                if (!req.isInternal()) {
                    notifyCounterpart(tenantId, ticket, byRequester, "New reply on ticket #" + ticket.getTicketNumber());
                }
                auditService.record(tenantId, "HelpdeskTicket", id, req.isInternal() ? "InternalNote" : "Comment", null, null);
                return detail(tenantId, ticket);
            });
    }

    @Transactional
    public Result<HelpdeskTicketDto> assign(UUID id, AssignTicketRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (agents(tenantId).stream().noneMatch(a -> a.userId().equals(req.assigneeUserId()))) {
            return Result.failure(DomainError.validation("HLP-007", "Tickets can only be assigned to helpdesk agents."));
        }
        return findTicket(tenantId, id)
            .flatMap(t -> Result.unless(!OPEN.contains(t.getStatus()), DomainError.conflict("HLP-008", "Only open tickets can be assigned.")).map(ok -> t))
            .map(ticket -> {
                ticket.setAssigneeUserId(req.assigneeUserId());
                if (ticket.getStatus() == TicketStatus.Open) {
                    ticket.setStatus(TicketStatus.InProgress);
                }
                ticketRepository.save(ticket);
                HelpdeskTicketDto dto = toDtos(tenantId, List.of(ticket)).getFirst();
                auditService.record(tenantId, "HelpdeskTicket", id, "Assign", null, dto);
                return dto;
            });
    }

    @Transactional
    public Result<HelpdeskTicketDto> changeStatus(UUID id, ChangeTicketStatusRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        boolean agent = isAgent();
        return visibleTicket(tenantId, id)
            .flatMap(t -> (agent ? AGENT_FLOW : REQUESTER_FLOW).check(t.getStatus(), req.status(), "HLP-009").map(ok -> t))
            .map(ticket -> {
                ticket.setStatus(req.status());
                ticket.setResolvedAtUtc(req.status() == TicketStatus.Resolved ? clock.now()
                    : req.status() == TicketStatus.Closed ? ticket.getResolvedAtUtc() : null);
                ticketRepository.save(ticket);
                if (req.note() != null && !req.note().isBlank()) {
                    HelpdeskComment note = new HelpdeskComment();
                    note.setTenantId(tenantId);
                    note.setHelpdeskTicketId(ticket.getId());
                    note.setAuthorUserId(CurrentUser.getUserIdOrNull());
                    note.setBody(req.note().trim());
                    note.setPostedAtUtc(clock.now());
                    commentRepository.save(note);
                }
                notifyCounterpart(tenantId, ticket, !agent, "Ticket #" + ticket.getTicketNumber() + " is " + req.status());
                HelpdeskTicketDto dto = toDtos(tenantId, List.of(ticket)).getFirst();
                auditService.record(tenantId, "HelpdeskTicket", id, "Status", null, dto);
                return dto;
            });
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private static boolean isAgent() {
        return CurrentUser.hasPermission(Helpdesk.AGENT);
    }

    private List<UserContact> agents(UUID tenantId) {
        return users.contactsWithPermission(tenantId, Helpdesk.AGENT).stream().filter(UserContact::isActive).toList();
    }

    private void notifyCounterpart(UUID tenantId, HelpdeskTicket ticket, boolean fromRequester, String title) {
        if (!fromRequester) {
            notifications.notifyEmployee(tenantId, ticket.getRequesterEmployeeId(), NotificationEventType.HelpdeskTicketUpdated, title,
                ticket.getSubject(), "HelpdeskTicket", ticket.getId().toString());
        } else if (ticket.getAssigneeUserId() != null) {
            notifications.dispatch(tenantId, agents(tenantId).stream().filter(a -> a.userId().equals(ticket.getAssigneeUserId())).toList(),
                NotificationEventType.HelpdeskTicketUpdated, title, ticket.getSubject(), "HelpdeskTicket", ticket.getId().toString());
        } else {
            notifications.notifyPermissionHolders(tenantId, Helpdesk.AGENT, NotificationEventType.HelpdeskTicketUpdated, title,
                ticket.getSubject(), "HelpdeskTicket", ticket.getId().toString());
        }
    }

    private Result<HelpdeskTicket> findTicket(UUID tenantId, UUID id) {
        return Result.of(ticketRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("HLP-010", "Ticket not found."));
    }

    private Result<HelpdeskTicket> visibleTicket(UUID tenantId, UUID id) {
        return findTicket(tenantId, id).flatMap(t -> Result.unless(!isAgent() && !t.getRequesterEmployeeId().equals(CurrentUser.getEmployeeIdOrNull()),
            DomainError.notFound("HLP-010", "Ticket not found.")).map(ok -> t));
    }

    private HelpdeskTicketDetailDto detail(UUID tenantId, HelpdeskTicket ticket) {
        boolean agent = isAgent();
        List<HelpdeskComment> comments = commentRepository.findAllByTenantIdAndHelpdeskTicketIdOrderByPostedAtUtcAsc(tenantId, ticket.getId())
            .stream().filter(c -> agent || !c.isInternal()).toList();
        Map<UUID, String> authors = users.displayNames(comments.stream().map(HelpdeskComment::getAuthorUserId).filter(Objects::nonNull).toList());
        return new HelpdeskTicketDetailDto(toDtos(tenantId, List.of(ticket)).getFirst(), comments.stream()
            .map(c -> new HelpdeskCommentDto(c.getId(), c.getAuthorUserId() == null ? "" : authors.getOrDefault(c.getAuthorUserId(), ""), c.getBody(),
                c.isInternal(), c.getPostedAtUtc())).toList(),
            (agent ? AGENT_FLOW : REQUESTER_FLOW).next(ticket.getStatus()));
    }

    private static HelpdeskCategoryDto toCategoryDto(HelpdeskCategory c) {
        return new HelpdeskCategoryDto(c.getId(), c.getCode(), c.getName(), c.getSlaHours(), c.isActive());
    }

    private List<HelpdeskTicketDto> toDtos(UUID tenantId, List<HelpdeskTicket> tickets) {
        Map<UUID, String> categories = categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(HelpdeskCategory::getId, HelpdeskCategory::getName));
        Map<UUID, String> requesters = employees.names(tenantId, tickets.stream().map(HelpdeskTicket::getRequesterEmployeeId).collect(Collectors.toSet()));
        Map<UUID, String> assignees = users.displayNames(tickets.stream().map(HelpdeskTicket::getAssigneeUserId).filter(Objects::nonNull).toList());
        Instant now = clock.now();
        return tickets.stream().map(t -> new HelpdeskTicketDto(t.getId(), t.getTicketNumber(), t.getRequesterEmployeeId(),
            requesters.getOrDefault(t.getRequesterEmployeeId(), ""), t.getHelpdeskCategoryId(), categories.getOrDefault(t.getHelpdeskCategoryId(), ""),
            t.getSubject(), t.getDescription(), t.getPriority(), t.getStatus(), t.getAssigneeUserId(),
            t.getAssigneeUserId() == null ? null : assignees.getOrDefault(t.getAssigneeUserId(), ""), t.getCreatedAtUtc(), t.getDueAtUtc(),
            t.getResolvedAtUtc(), OPEN.contains(t.getStatus()) && now.isAfter(t.getDueAtUtc()))).toList();
    }
}
