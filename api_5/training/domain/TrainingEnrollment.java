package com.hrm.api.training.domain;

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

@Entity
@Table(name = "training_enrollments",
    uniqueConstraints = @UniqueConstraint(name = "ux_training_enrollments_session_employee", columnNames = {"tenant_id", "training_session_id", "employee_id"}),
    indexes = @Index(name = "ix_training_enrollments_employee", columnList = "tenant_id, employee_id"))
public class TrainingEnrollment extends TenantScopedEntity {

    @Column(name = "training_session_id", nullable = false)
    private UUID trainingSessionId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private TrainingEnums.EnrollmentStatus status = TrainingEnums.EnrollmentStatus.Enrolled;

    @Column(name = "score", precision = 5, scale = 2)
    private BigDecimal score;

    @Column(name = "feedback", length = 2000)
    private String feedback = "";

    @Column(name = "completed_on")
    private LocalDate completedOn;

    public UUID getTrainingSessionId() { return trainingSessionId; }
    public void setTrainingSessionId(UUID trainingSessionId) { this.trainingSessionId = trainingSessionId; }
    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public TrainingEnums.EnrollmentStatus getStatus() { return status; }
    public void setStatus(TrainingEnums.EnrollmentStatus status) { this.status = status; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public LocalDate getCompletedOn() { return completedOn; }
    public void setCompletedOn(LocalDate completedOn) { this.completedOn = completedOn; }
}
