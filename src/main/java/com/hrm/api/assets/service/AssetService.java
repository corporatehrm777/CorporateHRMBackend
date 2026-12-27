package com.hrm.api.assets.service;

import com.hrm.api.assets.domain.Asset;
import com.hrm.api.assets.domain.AssetAssignment;
import com.hrm.api.assets.domain.AssetCategory;
import com.hrm.api.assets.domain.AssetEnums.AssetCondition;
import com.hrm.api.assets.domain.AssetEnums.AssetStatus;
import com.hrm.api.assets.dto.AssetDtos.AssetAssignmentDto;
import com.hrm.api.assets.dto.AssetDtos.AssetCategoryDto;
import com.hrm.api.assets.dto.AssetDtos.AssetDto;
import com.hrm.api.assets.dto.AssetDtos.AssignAssetRequest;
import com.hrm.api.assets.dto.AssetDtos.ReturnAssetRequest;
import com.hrm.api.assets.dto.AssetDtos.SaveAssetCategoryRequest;
import com.hrm.api.assets.dto.AssetDtos.SaveAssetRequest;
import com.hrm.api.assets.repository.AssetAssignmentRepository;
import com.hrm.api.assets.repository.AssetCategoryRepository;
import com.hrm.api.assets.repository.AssetRepository;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.tenancy.TenantContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Asset inventory and custody: assign to an employee, return (with condition), full hand-over history. */
@Service
public class AssetService {

    private final AssetCategoryRepository categoryRepository;
    private final AssetRepository assetRepository;
    private final AssetAssignmentRepository assignmentRepository;
    private final EmployeeDirectory employees;
    private final OrganizationDirectory organization;
    private final NotificationService notifications;
    private final AuditService auditService;

    public AssetService(
        AssetCategoryRepository categoryRepository,
        AssetRepository assetRepository,
        AssetAssignmentRepository assignmentRepository,
        EmployeeDirectory employees,
        OrganizationDirectory organization,
        NotificationService notifications,
        AuditService auditService
    ) {
        this.categoryRepository = categoryRepository;
        this.assetRepository = assetRepository;
        this.assignmentRepository = assignmentRepository;
        this.employees = employees;
        this.organization = organization;
        this.notifications = notifications;
        this.auditService = auditService;
    }

    // ---- Categories --------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AssetCategoryDto> getCategories() {
        UUID tenantId = TenantContext.requireTenantId();
        return categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .map(c -> new AssetCategoryDto(c.getId(), c.getCode(), c.getName(), c.isActive())).toList();
    }

    @Transactional
    public Result<AssetCategoryDto> saveCategory(UUID id, SaveAssetCategoryRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<AssetCategory> target = id == null ? Result.success(newCategory(tenantId))
            : Result.of(categoryRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("AST-001", "Asset category not found."));
        return target.flatMap(category -> {
            String code = req.code().trim().toUpperCase(Locale.ROOT);
            if (categoryRepository.existsByTenantIdAndCodeIgnoreCaseAndIdNot(tenantId, code, category.getId())) {
                return Result.failure(DomainError.conflict("AST-002", "An asset category with code " + code + " already exists."));
            }
            category.setCode(code);
            category.setName(req.name().trim());
            category.setActive(req.isActive());
            categoryRepository.save(category);
            AssetCategoryDto dto = new AssetCategoryDto(category.getId(), category.getCode(), category.getName(), category.isActive());
            auditService.record(tenantId, "AssetCategory", category.getId(), id == null ? "Create" : "Update", null, dto);
            return Result.success(dto);
        });
    }

    private static AssetCategory newCategory(UUID tenantId) {
        AssetCategory category = new AssetCategory();
        category.setTenantId(tenantId);
        return category;
    }

    // ---- Assets ------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AssetDto> getAssets() {
        UUID tenantId = TenantContext.requireTenantId();
        return toDtos(tenantId, assetRepository.findAllByTenantIdOrderByAssetTagAsc(tenantId));
    }

    /** Assets currently held by the caller. */
    @Transactional(readOnly = true)
    public List<AssetDto> getMyAssets() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        if (me == null) {
            return List.of();
        }
        List<UUID> held = assignmentRepository.findAllByTenantIdAndEmployeeIdAndReturnedOnIsNull(tenantId, me).stream()
            .map(AssetAssignment::getAssetId).toList();
        return held.isEmpty() ? List.of() : toDtos(tenantId, assetRepository.findAllByTenantIdAndIdIn(tenantId, held));
    }

    @Transactional
    public Result<AssetDto> createAsset(SaveAssetRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Asset asset = new Asset();
        asset.setTenantId(tenantId);
        return saveAsset(tenantId, asset, req, null);
    }

    @Transactional
    public Result<AssetDto> updateAsset(UUID id, SaveAssetRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findAsset(tenantId, id).flatMap(asset -> saveAsset(tenantId, asset, req, toDtos(tenantId, List.of(asset)).getFirst()));
    }

    private Result<AssetDto> saveAsset(UUID tenantId, Asset asset, SaveAssetRequest req, AssetDto before) {
        String tag = req.assetTag().trim().toUpperCase(Locale.ROOT);
        if (assetRepository.existsByTenantIdAndAssetTagIgnoreCaseAndIdNot(tenantId, tag, asset.getId())) {
            return Result.failure(DomainError.conflict("AST-003", "Asset tag " + tag + " is already in use."));
        }
        if (categoryRepository.findByIdAndTenantId(req.assetCategoryId(), tenantId).isEmpty()) {
            return Result.failure(DomainError.notFound("AST-004", "Asset category not found."));
        }
        if (req.branchId() != null && !organization.branchNames(tenantId).containsKey(req.branchId())) {
            return Result.failure(DomainError.notFound("AST-005", "Branch not found."));
        }
        boolean assigned = asset.getStatus() == AssetStatus.Assigned;
        if (assigned ? req.status() != AssetStatus.Assigned : req.status() == AssetStatus.Assigned) {
            return Result.failure(DomainError.validation("AST-006", "Use the assign and return actions to change custody."));
        }
        asset.setAssetTag(tag);
        asset.setName(req.name().trim());
        asset.setAssetCategoryId(req.assetCategoryId());
        asset.setSerialNumber(req.serialNumber() == null || req.serialNumber().isBlank() ? null : req.serialNumber().trim());
        asset.setBranchId(req.branchId());
        asset.setPurchaseDate(req.purchaseDate());
        asset.setPurchaseCost(req.purchaseCost() == null ? null : req.purchaseCost().setScale(2, RoundingMode.HALF_UP));
        asset.setCondition(req.condition());
        asset.setStatus(req.status());
        asset.setNotes(req.notes() == null ? "" : req.notes().trim());
        assetRepository.save(asset);
        AssetDto after = toDtos(tenantId, List.of(asset)).getFirst();
        auditService.record(tenantId, "Asset", asset.getId(), before == null ? "Create" : "Update", before, after);
        return Result.success(after);
    }

    @Transactional
    public Result<AssetDto> assign(UUID id, AssignAssetRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findAsset(tenantId, id)
            .flatMap(asset -> Result.unless(asset.getStatus() != AssetStatus.Available,
                DomainError.conflict("AST-007", "Only available assets can be assigned.")).map(ok -> asset))
            .flatMap(asset -> Result.unless(!employees.employeeExists(tenantId, req.employeeId()),
                DomainError.notFound("AST-008", "Employee not found.")).map(ok -> asset))
            .flatMap(asset -> Result.unless(req.expectedReturnOn() != null && req.expectedReturnOn().isBefore(req.assignedOn()),
                DomainError.validation("AST-009", "Expected return cannot precede the assignment date.")).map(ok -> asset))
            .map(asset -> {
                AssetAssignment assignment = new AssetAssignment();
                assignment.setTenantId(tenantId);
                assignment.setAssetId(asset.getId());
                assignment.setEmployeeId(req.employeeId());
                assignment.setAssignedOn(req.assignedOn());
                assignment.setExpectedReturnOn(req.expectedReturnOn());
                assignment.setNotes(req.notes() == null ? "" : req.notes().trim());
                assignmentRepository.save(assignment);
                asset.setStatus(AssetStatus.Assigned);
                assetRepository.save(asset);
                notifications.notifyEmployee(tenantId, req.employeeId(), NotificationEventType.AssetAssigned, "Asset assigned: " + asset.getName(),
                    asset.getAssetTag() + " was handed over to you on " + req.assignedOn() + ".", "Asset", asset.getId().toString());
                AssetDto dto = toDtos(tenantId, List.of(asset)).getFirst();
                auditService.record(tenantId, "Asset", asset.getId(), "Assign", null, dto);
                return dto;
            });
    }

    /** Damaged returns go to repair; everything else becomes available again. */
    @Transactional
    public Result<AssetDto> returnAsset(UUID id, ReturnAssetRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findAsset(tenantId, id).flatMap(asset -> Result.of(assignmentRepository.findFirstByTenantIdAndAssetIdAndReturnedOnIsNull(tenantId, id),
                DomainError.conflict("AST-010", "The asset is not assigned.")).flatMap(current -> {
            if (req.returnedOn().isBefore(current.getAssignedOn())) {
                return Result.failure(DomainError.validation("AST-011", "Return date cannot precede the assignment date."));
            }
            current.setReturnedOn(req.returnedOn());
            current.setConditionOnReturn(req.condition());
            if (req.notes() != null && !req.notes().isBlank()) {
                current.setNotes(req.notes().trim());
            }
            assignmentRepository.save(current);
            asset.setCondition(req.condition());
            asset.setStatus(req.condition() == AssetCondition.Damaged ? AssetStatus.UnderRepair : AssetStatus.Available);
            assetRepository.save(asset);
            AssetDto dto = toDtos(tenantId, List.of(asset)).getFirst();
            auditService.record(tenantId, "Asset", asset.getId(), "Return", null, dto);
            return Result.success(dto);
        }));
    }

    @Transactional(readOnly = true)
    public Result<List<AssetAssignmentDto>> getHistory(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return findAsset(tenantId, id).map(asset -> {
            List<AssetAssignment> rows = assignmentRepository.findAllByTenantIdAndAssetIdOrderByAssignedOnDesc(tenantId, id);
            Map<UUID, String> names = employees.names(tenantId, rows.stream().map(AssetAssignment::getEmployeeId).collect(Collectors.toSet()));
            return rows.stream().map(a -> new AssetAssignmentDto(a.getId(), a.getAssetId(), a.getEmployeeId(), names.getOrDefault(a.getEmployeeId(), ""),
                a.getAssignedOn(), a.getExpectedReturnOn(), a.getReturnedOn(), a.getConditionOnReturn(), a.getNotes())).toList();
        });
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private Result<Asset> findAsset(UUID tenantId, UUID id) {
        return Result.of(assetRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("AST-012", "Asset not found."));
    }

    private List<AssetDto> toDtos(UUID tenantId, List<Asset> assets) {
        Map<UUID, String> categories = categoryRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(AssetCategory::getId, AssetCategory::getName));
        Map<UUID, String> branches = organization.branchNames(tenantId);
        Map<UUID, AssetAssignment> holders = assignmentRepository.findAllByTenantIdAndReturnedOnIsNull(tenantId).stream()
            .collect(Collectors.toMap(AssetAssignment::getAssetId, Function.identity(), (a, b) -> a));
        Map<UUID, String> names = employees.names(tenantId, holders.values().stream().map(AssetAssignment::getEmployeeId).collect(Collectors.toSet()));
        return assets.stream().map(a -> {
            AssetAssignment h = holders.get(a.getId());
            return new AssetDto(a.getId(), a.getAssetTag(), a.getName(), a.getAssetCategoryId(), categories.getOrDefault(a.getAssetCategoryId(), ""),
                a.getSerialNumber(), a.getBranchId(), a.getBranchId() == null ? null : branches.getOrDefault(a.getBranchId(), ""), a.getPurchaseDate(),
                a.getPurchaseCost(), a.getCondition(), a.getStatus(), a.getNotes(), h == null ? null : h.getEmployeeId(),
                h == null ? null : names.getOrDefault(h.getEmployeeId(), ""), h == null ? null : h.getAssignedOn(), h == null ? null : h.getExpectedReturnOn());
        }).toList();
    }
}
