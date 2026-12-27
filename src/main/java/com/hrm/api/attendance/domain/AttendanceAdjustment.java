package com.hrm.api.attendance.domain;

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
@Table(name = "attendance_adjustments", indexes = @Index(name = "ix_attendance_adjustments_record", columnList = "tenant_id, attendance_record_id, approved_at_utc"))
public class AttendanceAdjustment extends TenantScopedEntity {

    @Column(name = "attendance_record_id", nullable = false)
    private UUID attendanceRecordId;

    @Column(name = "regularization_request_id")
    private UUID regularizationRequestId;

    @Column(name = "original_first_in_utc")
    private Instant originalFirstInUtc;

    @Column(name = "original_last_out_utc")
    private Instant originalLastOutUtc;

    @Enumerated(EnumType.STRING)
    @Column(name = "original_status", nullable = false, length = 32)
    private AttendanceEnums.AttendanceStatus originalStatus;

    @Column(name = "corrected_first_in_utc")
    private Instant correctedFirstInUtc;

    @Column(name = "corrected_last_out_utc")
    private Instant correctedLastOutUtc;

    @Enumerated(EnumType.STRING)
    @Column(name = "corrected_status", nullable = false, length = 32)
    private AttendanceEnums.AttendanceStatus correctedStatus;

    @Column(name = "adjusted_by_user_id", nullable = false)
    private UUID adjustedByUserId;

    @Column(name = "adjustment_reason", nullable = false, length = 500)
    private String adjustmentReason = "";

    @Column(name = "approved_at_utc", nullable = false)
    private Instant approvedAtUtc = Instant.now();

    public UUID getAttendanceRecordId() { return attendanceRecordId; }
    public void setAttendanceRecordId(UUID attendanceRecordId) { this.attendanceRecordId = attendanceRecordId; }
    public UUID getRegularizationRequestId() { return regularizationRequestId; }
    public void setRegularizationRequestId(UUID regularizationRequestId) { this.regularizationRequestId = regularizationRequestId; }
    public Instant getOriginalFirstInUtc() { return originalFirstInUtc; }
    public void setOriginalFirstInUtc(Instant originalFirstInUtc) { this.originalFirstInUtc = originalFirstInUtc; }
    public Instant getOriginalLastOutUtc() { return originalLastOutUtc; }
    public void setOriginalLastOutUtc(Instant originalLastOutUtc) { this.originalLastOutUtc = originalLastOutUtc; }
    public AttendanceEnums.AttendanceStatus getOriginalStatus() { return originalStatus; }
    public void setOriginalStatus(AttendanceEnums.AttendanceStatus originalStatus) { this.originalStatus = originalStatus; }
    public Instant getCorrectedFirstInUtc() { return correctedFirstInUtc; }
    public void setCorrectedFirstInUtc(Instant correctedFirstInUtc) { this.correctedFirstInUtc = correctedFirstInUtc; }
    public Instant getCorrectedLastOutUtc() { return correctedLastOutUtc; }
    public void setCorrectedLastOutUtc(Instant correctedLastOutUtc) { this.correctedLastOutUtc = correctedLastOutUtc; }
    public AttendanceEnums.AttendanceStatus getCorrectedStatus() { return correctedStatus; }
    public void setCorrectedStatus(AttendanceEnums.AttendanceStatus correctedStatus) { this.correctedStatus = correctedStatus; }
    public UUID getAdjustedByUserId() { return adjustedByUserId; }
    public void setAdjustedByUserId(UUID adjustedByUserId) { this.adjustedByUserId = adjustedByUserId; }
    public String getAdjustmentReason() { return adjustmentReason; }
    public void setAdjustmentReason(String adjustmentReason) { this.adjustmentReason = adjustmentReason; }
    public Instant getApprovedAtUtc() { return approvedAtUtc; }
    public void setApprovedAtUtc(Instant approvedAtUtc) { this.approvedAtUtc = approvedAtUtc; }
}
