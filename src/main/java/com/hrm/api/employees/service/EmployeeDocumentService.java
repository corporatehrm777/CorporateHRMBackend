package com.hrm.api.employees.service;

import com.hrm.api.employees.domain.EmployeeDocument;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDocumentDto;
import com.hrm.api.employees.dto.EmployeeDtos.UpdateDocumentMetadataRequest;
import com.hrm.api.employees.repository.EmployeeDocumentRepository;
import com.hrm.api.employees.repository.EmployeeRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog.Employees;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.storage.StoredFiles.DownloadedFile;
import com.hrm.api.shared.storage.StoredFiles.StoredFile;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Employee documents (SRS 15): categorised uploads with an allowlisted type and size, versions kept
 * as history, metadata edits, archiving, and visibility + confidentiality checks on every read.
 */
@Service
public class EmployeeDocumentService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeAccessScope accessScope;
    private final StoredFiles files;
    private final AuditService auditService;
    private final TenantClock clock;

    public EmployeeDocumentService(
        EmployeeRepository employeeRepository,
        EmployeeDocumentRepository documentRepository,
        EmployeeAccessScope accessScope,
        StoredFiles files,
        AuditService auditService,
        TenantClock clock
    ) {
        this.employeeRepository = employeeRepository;
        this.documentRepository = documentRepository;
        this.accessScope = accessScope;
        this.files = files;
        this.auditService = auditService;
        this.clock = clock;
    }

    /** Current, non-archived documents the caller may see. */
    @Transactional(readOnly = true)
    public Result<List<EmployeeDocumentDto>> list(UUID employeeId) {
        UUID tenantId = TenantContext.requireTenantId();
        if (!canSeeEmployee(tenantId, employeeId)) {
            return Result.failure(DomainError.forbidden("EMP-003", "Access to this employee's documents is restricted."));
        }
        boolean confidential = CurrentUser.hasPermission(Employees.MANAGE_CONFIDENTIAL_DOCS);
        return Result.success(documentRepository
            .findAllByTenantIdAndEmployeeIdAndIsCurrentTrueAndArchivedAtUtcIsNullOrderByUploadedAtUtcDesc(tenantId, employeeId).stream()
            .filter(d -> !d.isConfidential() || confidential).map(EmployeeDetailAssembler::toDocumentDto).toList());
    }

    /** Every version of one document, newest first (document history). */
    @Transactional(readOnly = true)
    public Result<List<EmployeeDocumentDto>> versions(UUID employeeId, UUID documentId) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<EmployeeDocument> doc = readable(tenantId, employeeId, documentId);
        if (doc.isFailure()) {
            return doc.propagateFailure();
        }
        return Result.success(documentRepository
            .findAllByTenantIdAndEmployeeIdAndDocumentGroupIdOrderByVersionDesc(tenantId, employeeId, doc.getValue().getDocumentGroupId())
            .stream().map(EmployeeDetailAssembler::toDocumentDto).toList());
    }

    @Transactional
    public Result<EmployeeDocumentDto> upload(UUID employeeId, String title, EmployeeEnums.DocumentCategory category,
                                              boolean confidential, MultipartFile file) {
        UUID tenantId = TenantContext.requireTenantId();
        if (!employeeRepository.existsByIdAndTenantId(employeeId, tenantId)) {
            return Result.failure(DomainError.notFound("EMP-002", "Employee not found."));
        }
        if (confidential && !CurrentUser.hasPermission(Employees.MANAGE_CONFIDENTIAL_DOCS)) {
            return Result.failure(DomainError.forbidden("EMP-006", "Permission required for confidential documents."));
        }
        Result<StoredFile> stored = store(tenantId, employeeId, file);
        if (stored.isFailure()) {
            return stored.propagateFailure();
        }
        EmployeeDocument doc = newVersion(tenantId, employeeId, stored.getValue(), 1, null);
        doc.setDocumentGroupId(doc.getId());
        doc.setTitle(title != null && !title.isBlank() ? title.trim() : stored.getValue().fileName());
        doc.setCategory(category != null ? category : EmployeeEnums.DocumentCategory.Other);
        doc.setConfidential(confidential);
        documentRepository.save(doc);
        auditService.record(tenantId, "EmployeeDocument", doc.getId(), "Upload", null,
            Map.of("employeeId", employeeId, "category", doc.getCategory(), "confidential", confidential));
        return Result.success(EmployeeDetailAssembler.toDocumentDto(doc));
    }

    /** Uploads a new version; the previous one stays downloadable as history (DOC "update documents"). */
    @Transactional
    public Result<EmployeeDocumentDto> uploadVersion(UUID employeeId, UUID documentId, String notes, MultipartFile file) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<EmployeeDocument> current = writable(tenantId, employeeId, documentId);
        if (current.isFailure()) {
            return current.propagateFailure();
        }
        Result<StoredFile> stored = store(tenantId, employeeId, file);
        if (stored.isFailure()) {
            return stored.propagateFailure();
        }
        List<EmployeeDocument> group = documentRepository.findAllByTenantIdAndEmployeeIdAndDocumentGroupIdOrderByVersionDesc(
            tenantId, employeeId, current.getValue().getDocumentGroupId());
        group.forEach(v -> v.setCurrent(false));
        EmployeeDocument latest = group.getFirst();
        EmployeeDocument doc = newVersion(tenantId, employeeId, stored.getValue(), latest.getVersion() + 1,
            notes != null && !notes.isBlank() ? notes.trim() : null);
        doc.setDocumentGroupId(latest.getDocumentGroupId());
        doc.setTitle(latest.getTitle());
        doc.setCategory(latest.getCategory());
        doc.setConfidential(latest.isConfidential());
        documentRepository.save(doc);
        auditService.record(tenantId, "EmployeeDocument", doc.getId(), "UploadVersion", latest.getVersion(), doc.getVersion());
        return Result.success(EmployeeDetailAssembler.toDocumentDto(doc));
    }

    /** Title, category and confidentiality of all versions of a document (DOC "maintain metadata"). */
    @Transactional
    public Result<EmployeeDocumentDto> updateMetadata(UUID employeeId, UUID documentId, UpdateDocumentMetadataRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<EmployeeDocument> current = writable(tenantId, employeeId, documentId);
        if (current.isFailure()) {
            return current.propagateFailure();
        }
        if (req.isConfidential() && !CurrentUser.hasPermission(Employees.MANAGE_CONFIDENTIAL_DOCS)) {
            return Result.failure(DomainError.forbidden("EMP-006", "Permission required for confidential documents."));
        }
        EmployeeDocumentDto before = EmployeeDetailAssembler.toDocumentDto(current.getValue());
        List<EmployeeDocument> group = documentRepository.findAllByTenantIdAndEmployeeIdAndDocumentGroupIdOrderByVersionDesc(
            tenantId, employeeId, current.getValue().getDocumentGroupId());
        group.forEach(v -> {
            v.setTitle(req.title().trim());
            v.setCategory(req.category());
            v.setConfidential(req.isConfidential());
        });
        EmployeeDocument head = group.stream().filter(EmployeeDocument::isCurrent).findFirst().orElse(group.getFirst());
        EmployeeDocumentDto after = EmployeeDetailAssembler.toDocumentDto(head);
        auditService.record(tenantId, "EmployeeDocument", head.getDocumentGroupId(), "UpdateMetadata", before, after);
        return Result.success(after);
    }

    /** Archives a document with all versions; files are kept for history and audit. */
    @Transactional
    public Result<Void> archive(UUID employeeId, UUID documentId) {
        UUID tenantId = TenantContext.requireTenantId();
        Result<EmployeeDocument> current = writable(tenantId, employeeId, documentId);
        if (current.isFailure()) {
            return current.propagateFailure();
        }
        var now = clock.now();
        documentRepository.findAllByTenantIdAndEmployeeIdAndDocumentGroupIdOrderByVersionDesc(
            tenantId, employeeId, current.getValue().getDocumentGroupId()).forEach(v -> v.setArchivedAtUtc(now));
        auditService.record(tenantId, "EmployeeDocument", current.getValue().getDocumentGroupId(), "Archive", null, current.getValue().getTitle());
        return Result.ok();
    }

    @Transactional(readOnly = true)
    public Result<DownloadedFile> download(UUID employeeId, UUID documentId) {
        UUID tenantId = TenantContext.requireTenantId();
        return readable(tenantId, employeeId, documentId).flatMap(doc -> files.open(doc.getFileName(), doc.getContentType(),
            doc.getStorageKey(), DomainError.notFound("EMP-011", "Document file missing from storage.")));
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private Result<StoredFile> store(UUID tenantId, UUID employeeId, MultipartFile file) {
        return files.store(tenantId + "/" + employeeId, file, DomainError.external("EMP-008", "Failed to store document."));
    }

    private EmployeeDocument newVersion(UUID tenantId, UUID employeeId, StoredFile file, int version, String notes) {
        EmployeeDocument doc = new EmployeeDocument();
        doc.setTenantId(tenantId);
        doc.setEmployeeId(employeeId);
        doc.setFileName(file.fileName());
        doc.setContentType(file.contentType());
        doc.setStorageKey(file.storageKey());
        doc.setSizeBytes(file.sizeBytes());
        doc.setVersion(version);
        doc.setCurrent(true);
        doc.setVersionNotes(notes);
        doc.setUploadedByUserId(CurrentUser.getUserIdOrNull());
        doc.setUploadedAtUtc(clock.now());
        return doc;
    }

    private boolean canSeeEmployee(UUID tenantId, UUID employeeId) {
        return accessScope.resolve(tenantId, List.of(Employees.READ_ALL), List.of(Employees.READ_TEAM)).canSee(employeeId);
    }

    private Result<EmployeeDocument> readable(UUID tenantId, UUID employeeId, UUID documentId) {
        if (!canSeeEmployee(tenantId, employeeId)) {
            return Result.failure(DomainError.forbidden("EMP-003", "Access to this employee's documents is restricted."));
        }
        EmployeeDocument doc = documentRepository.findByIdAndTenantIdAndEmployeeId(documentId, tenantId, employeeId).orElse(null);
        if (doc == null) {
            return Result.failure(DomainError.notFound("EMP-009", "Document not found."));
        }
        if (doc.isConfidential() && !CurrentUser.hasPermission(Employees.MANAGE_CONFIDENTIAL_DOCS)) {
            return Result.failure(DomainError.forbidden("EMP-010", "Confidential document access denied."));
        }
        return Result.success(doc);
    }

    private Result<EmployeeDocument> writable(UUID tenantId, UUID employeeId, UUID documentId) {
        Result<EmployeeDocument> doc = readable(tenantId, employeeId, documentId);
        if (doc.isFailure()) {
            return doc;
        }
        if (doc.getValue().getArchivedAtUtc() != null) {
            return Result.failure(DomainError.validation("EMP-017", "Archived documents cannot be changed."));
        }
        return doc;
    }
}
