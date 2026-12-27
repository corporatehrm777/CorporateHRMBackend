package com.hrm.api.performance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "review_cycles", indexes = @Index(name = "ix_review_cycles_period", columnList = "tenant_id, period_start"))
public class ReviewCycle extends TenantScopedEntity {

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "self_review_due", nullable = false)
    private LocalDate selfReviewDue;

    @Column(name = "manager_review_due", nullable = false)
    private LocalDate managerReviewDue;

    @Column(name = "rating_scale_max", nullable = false)
    private int ratingScaleMax;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private PerformanceEnums.CycleStatus status = PerformanceEnums.CycleStatus.Draft;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public LocalDate getSelfReviewDue() { return selfReviewDue; }
    public void setSelfReviewDue(LocalDate selfReviewDue) { this.selfReviewDue = selfReviewDue; }
    public LocalDate getManagerReviewDue() { return managerReviewDue; }
    public void setManagerReviewDue(LocalDate managerReviewDue) { this.managerReviewDue = managerReviewDue; }
    public int getRatingScaleMax() { return ratingScaleMax; }
    public void setRatingScaleMax(int ratingScaleMax) { this.ratingScaleMax = ratingScaleMax; }
    public PerformanceEnums.CycleStatus getStatus() { return status; }
    public void setStatus(PerformanceEnums.CycleStatus status) { this.status = status; }
}
