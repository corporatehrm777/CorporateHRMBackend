package com.hrm.api.recruitment.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** A candidate in the pipeline of one opening, including the offer made to them. */
@Entity
@Table(name = "job_applications",
    uniqueConstraints = @UniqueConstraint(name = "ux_job_applications_candidate", columnNames = {"tenant_id", "job_opening_id", "candidate_id"}),
    indexes = @Index(name = "ix_job_applications_opening_stage", columnList = "tenant_id, job_opening_id, stage"))
public class JobApplication extends TenantScopedEntity {

    @Column(name = "job_opening_id", nullable = false)
    private UUID jobOpeningId;

    @Column(name = "candidate_id", nullable = false)
    private UUID candidateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false, length = 24)
    private RecruitmentEnums.ApplicationStage stage = RecruitmentEnums.ApplicationStage.Applied;

    @Column(name = "applied_on", nullable = false)
    private LocalDate appliedOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "offer_status", nullable = false, length = 24)
    private RecruitmentEnums.OfferStatus offerStatus = RecruitmentEnums.OfferStatus.NotExtended;

    @Column(name = "offered_annual_ctc", precision = 14, scale = 2)
    private BigDecimal offeredAnnualCtc;

    @Column(name = "offered_joining_date")
    private LocalDate offeredJoiningDate;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "hired_employee_id")
    private UUID hiredEmployeeId;

    public UUID getJobOpeningId() { return jobOpeningId; }
    public void setJobOpeningId(UUID jobOpeningId) { this.jobOpeningId = jobOpeningId; }
    public UUID getCandidateId() { return candidateId; }
    public void setCandidateId(UUID candidateId) { this.candidateId = candidateId; }
    public RecruitmentEnums.ApplicationStage getStage() { return stage; }
    public void setStage(RecruitmentEnums.ApplicationStage stage) { this.stage = stage; }
    public LocalDate getAppliedOn() { return appliedOn; }
    public void setAppliedOn(LocalDate appliedOn) { this.appliedOn = appliedOn; }
    public RecruitmentEnums.OfferStatus getOfferStatus() { return offerStatus; }
    public void setOfferStatus(RecruitmentEnums.OfferStatus offerStatus) { this.offerStatus = offerStatus; }
    public BigDecimal getOfferedAnnualCtc() { return offeredAnnualCtc; }
    public void setOfferedAnnualCtc(BigDecimal offeredAnnualCtc) { this.offeredAnnualCtc = offeredAnnualCtc; }
    public LocalDate getOfferedJoiningDate() { return offeredJoiningDate; }
    public void setOfferedJoiningDate(LocalDate offeredJoiningDate) { this.offeredJoiningDate = offeredJoiningDate; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public UUID getHiredEmployeeId() { return hiredEmployeeId; }
    public void setHiredEmployeeId(UUID hiredEmployeeId) { this.hiredEmployeeId = hiredEmployeeId; }
}
