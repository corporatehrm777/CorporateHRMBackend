package com.hrm.api.biometrics.domain;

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
@Table(name = "biometric_sync_logs", indexes = {
    @Index(name = "ix_bio_sync_logs_tenant_started", columnList = "tenant_id, started_at_utc"),
    @Index(name = "ix_bio_sync_logs_started_status", columnList = "started_at_utc, status")
})
public class BiometricSyncLog extends TenantScopedEntity {

    @Column(name = "api_configuration_id", nullable = false)
    private UUID apiConfigurationId;

    @Column(name = "biometric_machine_id")
    private UUID biometricMachineId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_mode", nullable = false, length = 24)
    private BiometricEnums.SyncTriggerMode triggerMode = BiometricEnums.SyncTriggerMode.Manual;

    @Column(name = "started_at_utc", nullable = false)
    private Instant startedAtUtc = Instant.now();

    @Column(name = "completed_at_utc")
    private Instant completedAtUtc;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private BiometricEnums.SyncLogStatus status = BiometricEnums.SyncLogStatus.Success;

    @Column(name = "records_retrieved", nullable = false)
    private int recordsRetrieved;

    @Column(name = "records_inserted", nullable = false)
    private int recordsInserted;

    @Column(name = "duplicates_skipped", nullable = false)
    private int duplicatesSkipped;

    @Column(name = "unmapped_count", nullable = false)
    private int unmappedCount;

    /** Records rejected by validation (missing fields, invalid or future timestamps). */
    @Column(name = "rejected_count", nullable = false)
    private int rejectedCount;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "range_from_date")
    private java.time.LocalDate rangeFromDate;

    @Column(name = "range_to_date")
    private java.time.LocalDate rangeToDate;

    public java.time.LocalDate getRangeFromDate() { return rangeFromDate; }
    public void setRangeFromDate(java.time.LocalDate rangeFromDate) { this.rangeFromDate = rangeFromDate; }
    public java.time.LocalDate getRangeToDate() { return rangeToDate; }
    public void setRangeToDate(java.time.LocalDate rangeToDate) { this.rangeToDate = rangeToDate; }

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "parent_sync_log_id")
    private UUID parentSyncLogId;

    public UUID getApiConfigurationId() { return apiConfigurationId; }
    public void setApiConfigurationId(UUID apiConfigurationId) { this.apiConfigurationId = apiConfigurationId; }
    public UUID getBiometricMachineId() { return biometricMachineId; }
    public void setBiometricMachineId(UUID biometricMachineId) { this.biometricMachineId = biometricMachineId; }
    public BiometricEnums.SyncTriggerMode getTriggerMode() { return triggerMode; }
    public void setTriggerMode(BiometricEnums.SyncTriggerMode triggerMode) { this.triggerMode = triggerMode; }
    public Instant getStartedAtUtc() { return startedAtUtc; }
    public void setStartedAtUtc(Instant startedAtUtc) { this.startedAtUtc = startedAtUtc; }
    public Instant getCompletedAtUtc() { return completedAtUtc; }
    public void setCompletedAtUtc(Instant completedAtUtc) { this.completedAtUtc = completedAtUtc; }
    public BiometricEnums.SyncLogStatus getStatus() { return status; }
    public void setStatus(BiometricEnums.SyncLogStatus status) { this.status = status; }
    public int getRecordsRetrieved() { return recordsRetrieved; }
    public void setRecordsRetrieved(int recordsRetrieved) { this.recordsRetrieved = recordsRetrieved; }
    public int getRecordsInserted() { return recordsInserted; }
    public void setRecordsInserted(int recordsInserted) { this.recordsInserted = recordsInserted; }
    public int getDuplicatesSkipped() { return duplicatesSkipped; }
    public void setDuplicatesSkipped(int duplicatesSkipped) { this.duplicatesSkipped = duplicatesSkipped; }
    public int getUnmappedCount() { return unmappedCount; }
    public void setUnmappedCount(int unmappedCount) { this.unmappedCount = unmappedCount; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public UUID getParentSyncLogId() { return parentSyncLogId; }
    public void setParentSyncLogId(UUID parentSyncLogId) { this.parentSyncLogId = parentSyncLogId; }

    public int getRejectedCount() { return rejectedCount; }
    public void setRejectedCount(int rejectedCount) { this.rejectedCount = rejectedCount; }
}
