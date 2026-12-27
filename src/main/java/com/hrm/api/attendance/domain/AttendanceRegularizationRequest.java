package com.hrm.api.attendance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "attendance_regularization_requests", indexes = {
    @Index(name = "ix_regularizations_tenant_created", columnList = "tenant_id, created_at_utc"),
    @Index(name = "ix_regularizations_tenant_emp_created", columnList = "tenant_id, employee_id, created_at_utc"),
    @Index(name = "ix_regularizations_tenant_status", columnList = "tenant_id, status")
})
public class AttendanceRegularizationRequest extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "attendance_record_id")
    private UUID attendanceRecordId;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "existing_first_in_utc")
    private Instant existingFirstInUtc;

    @Column(name = "existing_last_out_utc")
    private Instant existingLastOutUtc;

    @Column(name = "requested_in_utc", nullable = false)
    private Instant requestedInUtc;

    @Column(name = "requested_out_utc", nullable = false)
    private Instant requestedOutUtc;

    @Enumerated(EnumType.STRING)
    @Column(name = "requested_status", nullable = false, length = 32)
    private AttendanceEnums.AttendanceStatus requestedStatus = AttendanceEnums.AttendanceStatus.Present;

    @Column(name = "reason", nullable = false, length = 600)
    private String reason = "";

    @Column(name = "supporting_document_name", length = 260)
    private String supportingDocumentName;

    @Column(name = "supporting_document_storage_key", length = 400)
    private String supportingDocumentStorageKey;

    @Column(name = "supporting_document_content_type", length = 128)
    private String supportingDocumentContentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private AttendanceEnums.RegularizationStatus status = AttendanceEnums.RegularizationStatus.Pending;

    @Column(name = "manager_reviewer_id")
    private UUID managerReviewerId;

    @Column(name = "manager_reviewed_at_utc")
    private Instant managerReviewedAtUtc;

    @Column(name = "hr_reviewer_id")
    private UUID hrReviewerId;

    @Column(name = "hr_reviewed_at_utc")
    private Instant hrReviewedAtUtc;

    @Column(name = "reviewer_comment", length = 500)
    private String reviewerComment;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getAttendanceRecordId() { return attendanceRecordId; }
    public void setAttendanceRecordId(UUID attendanceRecordId) { this.attendanceRecordId = attendanceRecordId; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }
    public Instant getExistingFirstInUtc() { return existingFirstInUtc; }
    public void setExistingFirstInUtc(Instant existingFirstInUtc) { this.existingFirstInUtc = existingFirstInUtc; }
    public Instant getExistingLastOutUtc() { return existingLastOutUtc; }
    public void setExistingLastOutUtc(Instant existingLastOutUtc) { this.existingLastOutUtc = existingLastOutUtc; }
    public Instant getRequestedInUtc() { return requestedInUtc; }
    public void setRequestedInUtc(Instant requestedInUtc) { this.requestedInUtc = requestedInUtc; }
    public Instant getRequestedOutUtc() { return requestedOutUtc; }
    public void setRequestedOutUtc(Instant requestedOutUtc) { this.requestedOutUtc = requestedOutUtc; }
    public AttendanceEnums.AttendanceStatus getRequestedStatus() { return requestedStatus; }
    public void setRequestedStatus(AttendanceEnums.AttendanceStatus requestedStatus) { this.requestedStatus = requestedStatus; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getSupportingDocumentName() { return supportingDocumentName; }
    public void setSupportingDocumentName(String supportingDocumentName) { this.supportingDocumentName = supportingDocumentName; }
    public AttendanceEnums.RegularizationStatus getStatus() { return status; }
    public void setStatus(AttendanceEnums.RegularizationStatus status) { this.status = status; }
    public UUID getManagerReviewerId() { return managerReviewerId; }
    public void setManagerReviewerId(UUID managerReviewerId) { this.managerReviewerId = managerReviewerId; }
    public Instant getManagerReviewedAtUtc() { return managerReviewedAtUtc; }
    public void setManagerReviewedAtUtc(Instant managerReviewedAtUtc) { this.managerReviewedAtUtc = managerReviewedAtUtc; }
    public UUID getHrReviewerId() { return hrReviewerId; }
    public void setHrReviewerId(UUID hrReviewerId) { this.hrReviewerId = hrReviewerId; }
    public Instant getHrReviewedAtUtc() { return hrReviewedAtUtc; }
    public void setHrReviewedAtUtc(Instant hrReviewedAtUtc) { this.hrReviewedAtUtc = hrReviewedAtUtc; }
    public String getReviewerComment() { return reviewerComment; }
    public void setReviewerComment(String reviewerComment) { this.reviewerComment = reviewerComment; }

    public String getSupportingDocumentStorageKey() { return supportingDocumentStorageKey; }
    public void setSupportingDocumentStorageKey(String value) { this.supportingDocumentStorageKey = value; }
    public String getSupportingDocumentContentType() { return supportingDocumentContentType; }
    public void setSupportingDocumentContentType(String value) { this.supportingDocumentContentType = value; }
}
