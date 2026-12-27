package com.hrm.api.employees.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "employee_documents", indexes = {
    @Index(name = "ix_emp_documents_tenant_employee_uploaded", columnList = "tenant_id, employee_id, uploaded_at_utc"),
    @Index(name = "ix_emp_documents_tenant_group", columnList = "tenant_id, document_group_id")
})
public class EmployeeDocument extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    /** All versions of one logical document share the id of its first version (DOC "maintain document history"). */
    @Column(name = "document_group_id", nullable = false)
    private UUID documentGroupId;

    @Column(name = "is_current", nullable = false)
    private boolean isCurrent = true;

    /** Archived documents leave the employee's list but stay in history and storage. */
    @Column(name = "archived_at_utc")
    private java.time.Instant archivedAtUtc;

    @Column(name = "version_notes", length = 300)
    private String versionNotes;

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private EmployeeEnums.DocumentCategory category = EmployeeEnums.DocumentCategory.Other;

    @Column(name = "file_name", nullable = false, length = 260)
    private String fileName = "";

    @Column(name = "content_type", nullable = false, length = 120)
    private String contentType = "application/octet-stream";

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "storage_key", nullable = false, length = 500)
    private String storageKey = "";

    @Column(name = "version", nullable = false)
    private int version = 1;

    @Column(name = "is_confidential", nullable = false)
    private boolean isConfidential;

    @Column(name = "uploaded_by_user_id", nullable = false)
    private UUID uploadedByUserId;

    @Column(name = "uploaded_at_utc", nullable = false)
    private Instant uploadedAtUtc;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public EmployeeEnums.DocumentCategory getCategory() { return category; }
    public void setCategory(EmployeeEnums.DocumentCategory category) { this.category = category; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public boolean isConfidential() { return isConfidential; }
    public void setConfidential(boolean confidential) { isConfidential = confidential; }
    public UUID getUploadedByUserId() { return uploadedByUserId; }
    public void setUploadedByUserId(UUID uploadedByUserId) { this.uploadedByUserId = uploadedByUserId; }
    public Instant getUploadedAtUtc() { return uploadedAtUtc; }
    public void setUploadedAtUtc(Instant uploadedAtUtc) { this.uploadedAtUtc = uploadedAtUtc; }

    public UUID getDocumentGroupId() { return documentGroupId; }
    public void setDocumentGroupId(UUID documentGroupId) { this.documentGroupId = documentGroupId; }
    public boolean isCurrent() { return isCurrent; }
    public void setCurrent(boolean current) { isCurrent = current; }
    public java.time.Instant getArchivedAtUtc() { return archivedAtUtc; }
    public void setArchivedAtUtc(java.time.Instant archivedAtUtc) { this.archivedAtUtc = archivedAtUtc; }
    public String getVersionNotes() { return versionNotes; }
    public void setVersionNotes(String versionNotes) { this.versionNotes = versionNotes; }
}
