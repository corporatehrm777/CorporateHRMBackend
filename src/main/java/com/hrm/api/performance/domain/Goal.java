package com.hrm.api.performance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "goals", indexes = @Index(name = "ix_goals_employee_cycle", columnList = "tenant_id, employee_id, review_cycle_id"))
public class Goal extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "review_cycle_id")
    private UUID reviewCycleId;

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Column(name = "description", length = 2000)
    private String description = "";

    @Column(name = "weight_percent", nullable = false)
    private int weightPercent;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(name = "progress_percent", nullable = false)
    private int progressPercent;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private PerformanceEnums.GoalStatus status = PerformanceEnums.GoalStatus.NotStarted;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getReviewCycleId() { return reviewCycleId; }
    public void setReviewCycleId(UUID reviewCycleId) { this.reviewCycleId = reviewCycleId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getWeightPercent() { return weightPercent; }
    public void setWeightPercent(int weightPercent) { this.weightPercent = weightPercent; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public PerformanceEnums.GoalStatus getStatus() { return status; }
    public void setStatus(PerformanceEnums.GoalStatus status) { this.status = status; }
}
