package com.hrm.api.performance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "performance_reviews",
    uniqueConstraints = @UniqueConstraint(name = "ux_performance_reviews_cycle_employee", columnNames = {"tenant_id", "review_cycle_id", "employee_id"}),
    indexes = @Index(name = "ix_performance_reviews_reviewer", columnList = "tenant_id, reviewer_employee_id, status"))
public class PerformanceReview extends TenantScopedEntity {

    @Column(name = "review_cycle_id", nullable = false)
    private UUID reviewCycleId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    /** Reporting manager when the cycle launched; null means HR completes the review. */
    @Column(name = "reviewer_employee_id")
    private UUID reviewerEmployeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private PerformanceEnums.ReviewStatus status = PerformanceEnums.ReviewStatus.PendingSelf;

    @Column(name = "self_rating")
    private Integer selfRating;

    @Column(name = "self_comments", length = 4000)
    private String selfComments;

    @Column(name = "self_submitted_at_utc")
    private Instant selfSubmittedAtUtc;

    @Column(name = "manager_rating")
    private Integer managerRating;

    @Column(name = "manager_comments", length = 4000)
    private String managerComments;

    @Column(name = "manager_submitted_at_utc")
    private Instant managerSubmittedAtUtc;

    public UUID getReviewCycleId() { return reviewCycleId; }
    public void setReviewCycleId(UUID reviewCycleId) { this.reviewCycleId = reviewCycleId; }
    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getReviewerEmployeeId() { return reviewerEmployeeId; }
    public void setReviewerEmployeeId(UUID reviewerEmployeeId) { this.reviewerEmployeeId = reviewerEmployeeId; }
    public PerformanceEnums.ReviewStatus getStatus() { return status; }
    public void setStatus(PerformanceEnums.ReviewStatus status) { this.status = status; }
    public Integer getSelfRating() { return selfRating; }
    public void setSelfRating(Integer selfRating) { this.selfRating = selfRating; }
    public String getSelfComments() { return selfComments; }
    public void setSelfComments(String selfComments) { this.selfComments = selfComments; }
    public Instant getSelfSubmittedAtUtc() { return selfSubmittedAtUtc; }
    public void setSelfSubmittedAtUtc(Instant selfSubmittedAtUtc) { this.selfSubmittedAtUtc = selfSubmittedAtUtc; }
    public Integer getManagerRating() { return managerRating; }
    public void setManagerRating(Integer managerRating) { this.managerRating = managerRating; }
    public String getManagerComments() { return managerComments; }
    public void setManagerComments(String managerComments) { this.managerComments = managerComments; }
    public Instant getManagerSubmittedAtUtc() { return managerSubmittedAtUtc; }
    public void setManagerSubmittedAtUtc(Instant managerSubmittedAtUtc) { this.managerSubmittedAtUtc = managerSubmittedAtUtc; }
}
