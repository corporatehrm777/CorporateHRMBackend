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

@Entity
@Table(name = "interviews", indexes = {
    @Index(name = "ix_interviews_application", columnList = "tenant_id, job_application_id"),
    @Index(name = "ix_interviews_interviewer", columnList = "tenant_id, interviewer_employee_id, scheduled_at_utc")
})
public class Interview extends TenantScopedEntity {

    @Column(name = "job_application_id", nullable = false)
    private UUID jobApplicationId;

    @Column(name = "round_name", nullable = false, length = 120)
    private String roundName = "";

    @Column(name = "scheduled_at_utc", nullable = false)
    private Instant scheduledAtUtc;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false, length = 24)
    private RecruitmentEnums.InterviewMode mode = RecruitmentEnums.InterviewMode.Video;

    @Column(name = "location", length = 500)
    private String location = "";

    @Column(name = "interviewer_employee_id", nullable = false)
    private UUID interviewerEmployeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "result", nullable = false, length = 24)
    private RecruitmentEnums.InterviewResult result = RecruitmentEnums.InterviewResult.Pending;

    @Column(name = "rating")
    private Integer rating;

    @Column(name = "feedback", length = 4000)
    private String feedback = "";

    public UUID getJobApplicationId() { return jobApplicationId; }
    public void setJobApplicationId(UUID jobApplicationId) { this.jobApplicationId = jobApplicationId; }
    public String getRoundName() { return roundName; }
    public void setRoundName(String roundName) { this.roundName = roundName; }
    public Instant getScheduledAtUtc() { return scheduledAtUtc; }
    public void setScheduledAtUtc(Instant scheduledAtUtc) { this.scheduledAtUtc = scheduledAtUtc; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public RecruitmentEnums.InterviewMode getMode() { return mode; }
    public void setMode(RecruitmentEnums.InterviewMode mode) { this.mode = mode; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public UUID getInterviewerEmployeeId() { return interviewerEmployeeId; }
    public void setInterviewerEmployeeId(UUID interviewerEmployeeId) { this.interviewerEmployeeId = interviewerEmployeeId; }
    public RecruitmentEnums.InterviewResult getResult() { return result; }
    public void setResult(RecruitmentEnums.InterviewResult result) { this.result = result; }
    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
}
