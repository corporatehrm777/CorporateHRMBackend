package com.hrm.api.attendance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "raw_punch_logs",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "deduplication_hash"}),
    indexes = {
        @Index(name = "ix_raw_punches_tenant_time", columnList = "tenant_id, punch_timestamp_utc"),
        @Index(name = "ix_raw_punches_tenant_emp_time", columnList = "tenant_id, employee_id, punch_timestamp_utc")
    })
public class RawPunchLog extends TenantScopedEntity {

    @Column(name = "biometric_machine_id")
    private UUID biometricMachineId;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(name = "biometric_employee_code", nullable = false, length = 64)
    private String biometricEmployeeCode = "";

    @Column(name = "punch_timestamp_utc", nullable = false)
    private Instant punchTimestampUtc;

    @Column(name = "punch_local_time", nullable = false)
    private LocalDateTime punchLocalTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 24)
    private AttendanceEnums.PunchEventType eventType = AttendanceEnums.PunchEventType.In;

    @Column(name = "source", nullable = false, length = 64)
    private String source = "BiometricApi";

    @Column(name = "deduplication_hash", nullable = false, length = 128)
    private String deduplicationHash = "";

    @Column(name = "is_valid_sequence", nullable = false)
    private boolean isValidSequence = true;

    @Column(name = "validation_message", length = 400)
    private String validationMessage;

    @Column(name = "batch_sync_log_id")
    private UUID batchSyncLogId;

    public UUID getBiometricMachineId() { return biometricMachineId; }
    public void setBiometricMachineId(UUID biometricMachineId) { this.biometricMachineId = biometricMachineId; }
    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public String getBiometricEmployeeCode() { return biometricEmployeeCode; }
    public void setBiometricEmployeeCode(String biometricEmployeeCode) { this.biometricEmployeeCode = biometricEmployeeCode; }
    public Instant getPunchTimestampUtc() { return punchTimestampUtc; }
    public void setPunchTimestampUtc(Instant punchTimestampUtc) { this.punchTimestampUtc = punchTimestampUtc; }
    public LocalDateTime getPunchLocalTime() { return punchLocalTime; }
    public void setPunchLocalTime(LocalDateTime punchLocalTime) { this.punchLocalTime = punchLocalTime; }
    public AttendanceEnums.PunchEventType getEventType() { return eventType; }
    public void setEventType(AttendanceEnums.PunchEventType eventType) { this.eventType = eventType; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getDeduplicationHash() { return deduplicationHash; }
    public void setDeduplicationHash(String deduplicationHash) { this.deduplicationHash = deduplicationHash; }
    public boolean isValidSequence() { return isValidSequence; }
    public void setValidSequence(boolean validSequence) { isValidSequence = validSequence; }
    public String getValidationMessage() { return validationMessage; }
    public void setValidationMessage(String validationMessage) { this.validationMessage = validationMessage; }
    public UUID getBatchSyncLogId() { return batchSyncLogId; }
    public void setBatchSyncLogId(UUID batchSyncLogId) { this.batchSyncLogId = batchSyncLogId; }
}
