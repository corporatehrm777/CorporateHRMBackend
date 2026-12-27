package com.hrm.api.recruitment.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Append-only pipeline history of an application. */
@Entity
@Table(name = "application_stage_changes", indexes = @Index(name = "ix_application_stage_changes", columnList = "tenant_id, job_application_id, changed_at_utc"))
public class ApplicationStageChange extends TenantScopedEntity {

    @Column(name = "job_application_id", nullable = false)
    private UUID jobApplicationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_stage", length = 24)
    private RecruitmentEnums.ApplicationStage fromStage;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_stage", nullable = false, length = 24)
    private RecruitmentEnums.ApplicationStage toStage;

    @Column(name = "changed_by_user_id")
    private UUID changedByUserId;

    @Column(name = "changed_at_utc", nullable = false)
    private Instant changedAtUtc;

    @Column(name = "notes", length = 500)
    private String notes = "";

    public UUID getJobApplicationId() { return jobApplicationId; }
    public void setJobApplicationId(UUID jobApplicationId) { this.jobApplicationId = jobApplicationId; }
    public RecruitmentEnums.ApplicationStage getFromStage() { return fromStage; }
    public void setFromStage(RecruitmentEnums.ApplicationStage fromStage) { this.fromStage = fromStage; }
    public RecruitmentEnums.ApplicationStage getToStage() { return toStage; }
    public void setToStage(RecruitmentEnums.ApplicationStage toStage) { this.toStage = toStage; }
    public UUID getChangedByUserId() { return changedByUserId; }
    public void setChangedByUserId(UUID changedByUserId) { this.changedByUserId = changedByUserId; }
    public Instant getChangedAtUtc() { return changedAtUtc; }
    public void setChangedAtUtc(Instant changedAtUtc) { this.changedAtUtc = changedAtUtc; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
