package com.hrm.api.expenses.service;

import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.dto.EmployeeDtos.VisibleEmployees;
import com.hrm.api.employees.service.EmployeeAccessScope;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.expenses.domain.ExpenseCategory;
import com.hrm.api.expenses.domain.ExpenseClaim;
import com.hrm.api.expenses.domain.ExpenseEnums.ClaimStatus;
import com.hrm.api.expenses.domain.ExpenseItem;
import com.hrm.api.expenses.dto.ExpenseDtos.DecideExpenseClaimRequest;
import com.hrm.api.expenses.dto.ExpenseDtos.ExpenseCategoryDto;
import com.hrm.api.expenses.dto.ExpenseDtos.ExpenseClaimDto;
import com.hrm.api.expenses.dto.ExpenseDtos.ExpenseItemDto;
import com.hrm.api.expenses.dto.ExpenseDtos.ReimburseExpenseClaimRequest;
import com.hrm.api.expenses.dto.ExpenseDtos.SaveExpenseCategoryRequest;
import com.hrm.api.expenses.dto.ExpenseDtos.SaveExpenseClaimRequest;
import com.hrm.api.expenses.dto.ExpenseDtos.SaveExpenseItemRequest;
import com.hrm.api.expenses.repository.ExpenseCategoryRepository;
import com.hrm.api.expenses.repository.ExpenseClaimRepository;
import com.hrm.api.expenses.repository.ExpenseItemRepository;
import com.hrm.api.payroll.service.PayrollConfigurationService;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.domain.StatusFlow;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog.Expenses;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.storage.StoredFiles.DownloadedFile;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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
import org.springframework.web.multipart.MultipartFile;

/**
 * Expense claims: draft with itemized receipts -> submitted -> reporting-manager approval (skipped when
 * the employee has no manager) -> finance approval -> reimbursed. Category limits and receipt rules
 * are checked on submission.
 */
@Service
public class ExpenseService {

    private static final List<String> ALL_SCOPE = List.of(Expenses.APPROVE_FINANCE, Expenses.MANAGE);
    private static final List<String> TEAM_SCOPE = List.of(Expenses.APPROVE_TEAM);
    private static final StatusFlow<ClaimStatus> FLOW = StatusFlow.of(ClaimStatus.class)
        .allow(ClaimStatus.Draft, ClaimStatus.Submitted, ClaimStatus.Cancelled)
        .allow(ClaimStatus.Submitted, ClaimStatus.ManagerApproved, ClaimStatus.Approved, ClaimStatus.Rejected, ClaimStatus.Cancelled)
        .allow(ClaimStatus.ManagerApproved, ClaimStatus.Approved, ClaimStatus.Rejected)
        .allow(ClaimStatus.Approved, ClaimStatus.Reimbursed)
        .build();

    private final ExpenseCategoryRepository categoryRepository;
    private final ExpenseClaimRepository claimRepository;
    private final ExpenseItemRepository itemRepository;
    private final EmployeeDirectory employees;
    private final EmployeeAccessScope accessScope;
    private final PayrollConfigurationService payroll;
    private final UserAccountService users;
    private final NotificationService notifications;
    private final StoredFiles files;
    private final AuditService auditService;
    private final TenantClock clock;
    private final int listLimit;

    public ExpenseService(
        ExpenseCategoryRepository categoryRepository,
        ExpenseClaimRepository claimRepository,
        ExpenseItemRepository itemRepository,
        EmployeeDirectory employees,
        EmployeeAccessScope accessScope,
        PayrollConfigurationService payroll,
        UserAccountService users,
        NotificationService notifications,
        StoredFiles files,
        AuditService auditService,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.categoryRepository = categoryRepository;
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.employees = employees;
        this.accessScope = accessScope;
        this.payroll = payroll;
        this.users = users;
        this.notifications = notifications;
        this.files = files;
        this.auditService = auditService;
        this.clock = clock;
        this.listLimit = properties.limits().workflowListLimit();
    }

    // ---- Categories --------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ExpenseCategoryDto> getCategories() {
        UUID tenantId = TenantContext.requireTenantId();
        return categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream().map(ExpenseService::toCategoryDto).toList();
    }

    @Transactional
    public Result<ExpenseCategoryDto> saveCategory(UUID id, SaveExpenseCategoryRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<ExpenseCategory> target = id == null ? Result.success(newCategory(tenantId))
            : Result.of(categoryRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("EXP-001", "Expense category not found."));
        return target.flatMap(category -> {
            String code = req.code().trim().toUpperCase(Locale.ROOT);
            if (categoryRepository.existsByTenantIdAndCodeIgnoreCaseAndIdNot(tenantId, code, category.getId())) {
                return Result.failure(DomainError.conflict("EXP-002", "An expense category with code " + code + " already exists."));
            }
            ExpenseCategoryDto before = id == null ? null : toCategoryDto(category);
            category.setCode(code);
            category.setName(req.name().trim());
            category.setClaimLimit(req.claimLimit());
            category.setRequiresReceipt(req.requiresReceipt());
            category.setActive(req.isActive());
            categoryRepository.save(category);
            ExpenseCategoryDto after = toCategoryDto(category);
            auditService.record(tenantId, "ExpenseCategory", category.getId(), id == null ? "Create" : "Update", before, after);
            return Result.success(after);
        });
    }

    private static ExpenseCategory newCategory(UUID tenantId) {
        ExpenseCategory category = new ExpenseCategory();
        category.setTenantId(tenantId);
        return category;
    }

    // ---- Claims ------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ExpenseClaimDto> getClaims() {
        UUID tenantId = TenantContext.requireTenantId();
        VisibleEmployees visible = accessScope.resolve(tenantId, ALL_SCOPE, TEAM_SCOPE);
        PageRequest page = PageRequest.of(0, listLimit);
        List<ExpenseClaim> claims = visible.all() ? claimRepository.findAllByTenantIdOrderByCreatedAtUtcDesc(tenantId, page)
            : visible.ids().isEmpty() ? List.of() : claimRepository.findAllByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(tenantId, visible.ids(), page);
        UUID me = CurrentUser.getEmployeeIdOrNull();
        // Other people's drafts are private to their author.
        return toDtos(tenantId, claims.stream().filter(c -> c.getStatus() != ClaimStatus.Draft || c.getEmployeeId().equals(me)).toList());
    }

    @Transactional
    public Result<ExpenseClaimDto> createClaim(SaveExpenseClaimRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        if (me == null) {
            return Result.failure(DomainError.forbidden("EXP-003", "Only users linked to an employee profile can claim expenses."));
        }
        ExpenseClaim claim = new ExpenseClaim();
        claim.setTenantId(tenantId);
        claim.setEmployeeId(me);
        claim.setCurrencyCode(payroll.currencyCode(tenantId));
        return saveDraft(tenantId, claim, req, true);
    }

    @Transactional
    public Result<ExpenseClaimDto> updateClaim(UUID id, SaveExpenseClaimRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return ownDraft(tenantId, id).flatMap(claim -> saveDraft(tenantId, claim, req, false));
    }

    private Result<ExpenseClaimDto> saveDraft(UUID tenantId, ExpenseClaim claim, SaveExpenseClaimRequest req, boolean created) {
        Map<UUID, ExpenseCategory> categories = categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(ExpenseCategory::getId, Function.identity()));
        if (req.items().stream().anyMatch(i -> !categories.containsKey(i.expenseCategoryId()) || !categories.get(i.expenseCategoryId()).isActive())) {
            return Result.failure(DomainError.validation("EXP-004", "Every item needs an active expense category."));
        }
        claim.setTitle(req.title().trim());
        claim.setTotalAmount(req.items().stream().map(SaveExpenseItemRequest::amount).reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP));
        claimRepository.save(claim);
        Map<UUID, ExpenseItem> existing = itemRepository.findAllByTenantIdAndExpenseClaimIdInOrderByExpenseDateAsc(tenantId, List.of(claim.getId()))
            .stream().collect(Collectors.toMap(ExpenseItem::getId, Function.identity()));
        Set<UUID> kept = new HashSet<>();
        for (SaveExpenseItemRequest r : req.items()) {
            ExpenseItem item = r.id() != null && existing.containsKey(r.id()) ? existing.get(r.id()) : new ExpenseItem();
            item.setTenantId(tenantId);
            item.setExpenseClaimId(claim.getId());
            item.setExpenseCategoryId(r.expenseCategoryId());
            item.setExpenseDate(r.expenseDate());
            item.setAmount(r.amount().setScale(2, RoundingMode.HALF_UP));
            item.setDescription(r.description().trim());
            itemRepository.save(item);
            kept.add(item.getId());
        }
        existing.values().stream().filter(i -> !kept.contains(i.getId())).forEach(itemRepository::delete);
        ExpenseClaimDto dto = toDtos(tenantId, List.of(claim)).getFirst();
        auditService.record(tenantId, "ExpenseClaim", claim.getId(), created ? "Create" : "Update", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<ExpenseClaimDto> uploadReceipt(UUID claimId, UUID itemId, MultipartFile file) {
        UUID tenantId = TenantContext.requireTenantId();
        return ownDraft(tenantId, claimId)
            .flatMap(claim -> Result.of(itemRepository.findByIdAndTenantIdAndExpenseClaimId(itemId, tenantId, claimId),
                DomainError.notFound("EXP-005", "Expense item not found.")).map(item -> new ClaimItem(claim, item)))
            .flatMap(target -> files.store(tenantId + "/expenses/" + claimId, file, DomainError.external("EXP-006", "Failed to store the receipt."))
                .map(stored -> {
                    target.item().setReceiptStorageKey(stored.storageKey());
                    target.item().setReceiptFileName(stored.fileName());
                    target.item().setReceiptContentType(stored.contentType());
                    itemRepository.save(target.item());
                    auditService.record(tenantId, "ExpenseClaim", claimId, "AttachReceipt", null, stored.fileName());
                    return toDtos(tenantId, List.of(target.claim())).getFirst();
                }));
    }

    private record ClaimItem(ExpenseClaim claim, ExpenseItem item) {}

    @Transactional(readOnly = true)
    public Result<DownloadedFile> downloadReceipt(UUID claimId, UUID itemId) {
        UUID tenantId = TenantContext.requireTenantId();
        DomainError notFound = DomainError.notFound("EXP-007", "Receipt not found.");
        return visibleClaim(tenantId, claimId)
            .flatMap(claim -> Result.of(itemRepository.findByIdAndTenantIdAndExpenseClaimId(itemId, tenantId, claimId), notFound))
            .flatMap(item -> files.open(item.getReceiptFileName(), item.getReceiptContentType(), item.getReceiptStorageKey(), notFound));
    }

    @Transactional
    public Result<ExpenseClaimDto> submit(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return ownDraft(tenantId, id).flatMap(claim -> validateForSubmission(tenantId, claim).map(ok -> {
            claim.setStatus(ClaimStatus.Submitted);
            claim.setSubmittedAtUtc(clock.now());
            claimRepository.save(claim);
            EmployeeSummary owner = employees.find(tenantId, claim.getEmployeeId()).orElse(null);
            String title = "Expense claim submitted: " + claim.getTitle();
            String message = (owner == null ? "An employee" : owner.fullName()) + " claimed " + claim.getTotalAmount() + " " + claim.getCurrencyCode() + ".";
            if (owner != null && owner.reportingManagerId() != null) {
                notifications.notifyEmployee(tenantId, owner.reportingManagerId(), NotificationEventType.ExpenseSubmitted, title, message,
                    "ExpenseClaim", claim.getId().toString());
            } else {
                notifications.notifyPermissionHolders(tenantId, Expenses.APPROVE_FINANCE, NotificationEventType.ExpenseSubmitted, title, message,
                    "ExpenseClaim", claim.getId().toString());
            }
            ExpenseClaimDto dto = toDtos(tenantId, List.of(claim)).getFirst();
            auditService.record(tenantId, "ExpenseClaim", id, "Submit", null, dto);
            return dto;
        }));
    }

    @Transactional
    public Result<ExpenseClaimDto> cancel(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return Result.of(claimRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("EXP-008", "Expense claim not found."))
            .flatMap(claim -> Result.unless(!claim.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull()),
                DomainError.forbidden("EXP-009", "Only the claimant can cancel a claim.")).map(ok -> claim))
            .flatMap(claim -> FLOW.check(claim.getStatus(), ClaimStatus.Cancelled, "EXP-010").map(ok -> claim))
            .map(claim -> transition(tenantId, claim, ClaimStatus.Cancelled, "Cancel"));
    }

    /**
     * Manager stage when the claim is Submitted and the claimant has a manager; otherwise the finance
     * stage. Nobody decides their own claim.
     */
    @Transactional
    public Result<ExpenseClaimDto> decide(UUID id, DecideExpenseClaimRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        return visibleClaim(tenantId, id).flatMap(claim -> {
            if (claim.getEmployeeId().equals(me)) {
                return Result.failure(DomainError.forbidden("EXP-011", "You cannot decide your own claim."));
            }
            UUID manager = employees.find(tenantId, claim.getEmployeeId()).map(EmployeeSummary::reportingManagerId).orElse(null);
            boolean managerStage = claim.getStatus() == ClaimStatus.Submitted && manager != null;
            boolean allowed = managerStage
                ? CurrentUser.hasPermission(Expenses.APPROVE_TEAM) && manager.equals(me)
                : CurrentUser.hasPermission(Expenses.APPROVE_FINANCE);
            if (!allowed) {
                return Result.failure(DomainError.forbidden("EXP-012", managerStage
                    ? "The claimant's reporting manager decides this stage." : "Finance approval permission is required."));
            }
            ClaimStatus next = !req.approve() ? ClaimStatus.Rejected : managerStage ? ClaimStatus.ManagerApproved : ClaimStatus.Approved;
            return FLOW.check(claim.getStatus(), next, "EXP-013").map(ok -> {
                if (managerStage) {
                    claim.setManagerDecidedByUserId(CurrentUser.getUserIdOrNull());
                    claim.setManagerDecidedAtUtc(clock.now());
                } else {
                    claim.setFinanceDecidedByUserId(CurrentUser.getUserIdOrNull());
                    claim.setFinanceDecidedAtUtc(clock.now());
                }
                claim.setDecisionComments(req.comments());
                ExpenseClaimDto dto = transition(tenantId, claim, next, req.approve() ? "Approve" : "Reject");
                if (next == ClaimStatus.ManagerApproved) {
                    notifications.notifyPermissionHolders(tenantId, Expenses.APPROVE_FINANCE, NotificationEventType.ExpenseSubmitted,
                        "Expense claim awaiting finance approval", claim.getTitle() + " was approved by the manager.", "ExpenseClaim", id.toString());
                } else {
                    notifications.notifyEmployee(tenantId, claim.getEmployeeId(), NotificationEventType.ExpenseDecided,
                        "Expense claim " + next, claim.getTitle() + " is " + next + ".", "ExpenseClaim", id.toString());
                }
                return dto;
            });
        });
    }

    @Transactional
    public Result<ExpenseClaimDto> reimburse(UUID id, ReimburseExpenseClaimRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return Result.of(claimRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("EXP-008", "Expense claim not found."))
            .flatMap(claim -> FLOW.check(claim.getStatus(), ClaimStatus.Reimbursed, "EXP-014").map(ok -> claim))
            .map(claim -> {
                claim.setReimbursedAtUtc(clock.now());
                claim.setPaymentReference(req.paymentReference().trim());
                ExpenseClaimDto dto = transition(tenantId, claim, ClaimStatus.Reimbursed, "Reimburse");
                notifications.notifyEmployee(tenantId, claim.getEmployeeId(), NotificationEventType.ExpenseDecided,
                    "Expense claim reimbursed", claim.getTitle() + " was reimbursed (" + claim.getPaymentReference() + ").", "ExpenseClaim", id.toString());
                return dto;
            });
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private ExpenseClaimDto transition(UUID tenantId, ExpenseClaim claim, ClaimStatus next, String action) {
        claim.setStatus(next);
        claimRepository.save(claim);
        ExpenseClaimDto dto = toDtos(tenantId, List.of(claim)).getFirst();
        auditService.record(tenantId, "ExpenseClaim", claim.getId(), action, null, dto);
        return dto;
    }

    private Result<Void> validateForSubmission(UUID tenantId, ExpenseClaim claim) {
        List<ExpenseItem> items = itemRepository.findAllByTenantIdAndExpenseClaimIdInOrderByExpenseDateAsc(tenantId, List.of(claim.getId()));
        if (items.isEmpty()) {
            return Result.failure(DomainError.validation("EXP-015", "Add at least one expense item."));
        }
        Map<UUID, ExpenseCategory> categories = categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(ExpenseCategory::getId, Function.identity()));
        Map<UUID, BigDecimal> perCategory = new HashMap<>();
        for (ExpenseItem item : items) {
            ExpenseCategory category = categories.get(item.getExpenseCategoryId());
            if (category == null || !category.isActive()) {
                return Result.failure(DomainError.validation("EXP-004", "Every item needs an active expense category."));
            }
            if (category.isRequiresReceipt() && item.getReceiptStorageKey() == null) {
                return Result.failure(DomainError.validation("EXP-016", "A receipt is required for \"" + item.getDescription() + "\"."));
            }
            perCategory.merge(category.getId(), item.getAmount(), BigDecimal::add);
        }
        for (Map.Entry<UUID, BigDecimal> e : perCategory.entrySet()) {
            ExpenseCategory category = categories.get(e.getKey());
            if (category.getClaimLimit() != null && e.getValue().compareTo(category.getClaimLimit()) > 0) {
                return Result.failure(DomainError.validation("EXP-017", category.getName() + " exceeds its claim limit of " + category.getClaimLimit() + "."));
            }
        }
        return Result.ok();
    }

    private Result<ExpenseClaim> ownDraft(UUID tenantId, UUID id) {
        ExpenseClaim claim = claimRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (claim == null || !claim.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull())) {
            return Result.failure(DomainError.notFound("EXP-008", "Expense claim not found."));
        }
        return Result.unless(claim.getStatus() != ClaimStatus.Draft, DomainError.conflict("EXP-018", "Only draft claims can be changed."))
            .map(ok -> claim);
    }

    private Result<ExpenseClaim> visibleClaim(UUID tenantId, UUID id) {
        ExpenseClaim claim = claimRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        boolean visible = claim != null && accessScope.resolve(tenantId, ALL_SCOPE, TEAM_SCOPE).canSee(claim.getEmployeeId())
            && (claim.getStatus() != ClaimStatus.Draft || claim.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull()));
        return visible ? Result.success(claim) : Result.failure(DomainError.notFound("EXP-008", "Expense claim not found."));
    }

    private static ExpenseCategoryDto toCategoryDto(ExpenseCategory c) {
        return new ExpenseCategoryDto(c.getId(), c.getCode(), c.getName(), c.getClaimLimit(), c.isRequiresReceipt(), c.isActive());
    }

    private List<ExpenseClaimDto> toDtos(UUID tenantId, List<ExpenseClaim> claims) {
        if (claims.isEmpty()) {
            return List.of();
        }
        Map<UUID, ExpenseCategory> categories = categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(ExpenseCategory::getId, Function.identity()));
        Map<UUID, List<ExpenseItemDto>> items = itemRepository.findAllByTenantIdAndExpenseClaimIdInOrderByExpenseDateAsc(tenantId,
                claims.stream().map(ExpenseClaim::getId).toList()).stream()
            .collect(Collectors.groupingBy(ExpenseItem::getExpenseClaimId, Collectors.mapping(i -> {
                ExpenseCategory c = categories.get(i.getExpenseCategoryId());
                return new ExpenseItemDto(i.getId(), i.getExpenseCategoryId(), c == null ? "" : c.getName(), i.getExpenseDate(), i.getAmount(),
                    i.getDescription(), i.getReceiptFileName(), c != null && c.isRequiresReceipt());
            }, Collectors.toList())));
        Map<UUID, String> people = employees.names(tenantId, claims.stream().map(ExpenseClaim::getEmployeeId).collect(Collectors.toSet()));
        Map<UUID, String> deciders = users.displayNames(claims.stream()
            .flatMap(c -> Stream.of(c.getManagerDecidedByUserId(), c.getFinanceDecidedByUserId())).filter(Objects::nonNull).toList());
        return claims.stream().map(c -> new ExpenseClaimDto(c.getId(), c.getEmployeeId(), people.getOrDefault(c.getEmployeeId(), ""), c.getTitle(),
            c.getStatus(), c.getTotalAmount(), c.getCurrencyCode(), c.getSubmittedAtUtc(),
            c.getManagerDecidedByUserId() == null ? null : deciders.getOrDefault(c.getManagerDecidedByUserId(), ""), c.getManagerDecidedAtUtc(),
            c.getFinanceDecidedByUserId() == null ? null : deciders.getOrDefault(c.getFinanceDecidedByUserId(), ""), c.getFinanceDecidedAtUtc(),
            c.getDecisionComments(), c.getReimbursedAtUtc(), c.getPaymentReference(), items.getOrDefault(c.getId(), List.of()))).toList();
    }
}
