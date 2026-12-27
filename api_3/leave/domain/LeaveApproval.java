package com.hrm.api.leave.domain;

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
@Table(name = "leave_approvals", indexes = @Index(name = "ix_leave_approvals_application", columnList = "leave_application_id, decided_at_utc"))
public class LeaveApproval extends TenantScopedEntity {

    @Column(name = "leave_application_id", nullable = false)
    private UUID leaveApplicationId;

    @Column(name = "approval_level", nullable = false)
    private int approvalLevel;

    @Column(name = "approver_user_id", nullable = false)
    private UUID approverUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 24)
    private LeaveEnums.LeaveApprovalDecision decision;

    @Column(name = "comments", length = 500)
    private String comments;

    @Column(name = "decided_at_utc", nullable = false)
    private Instant decidedAtUtc = Instant.now();

    public UUID getLeaveApplicationId() { return leaveApplicationId; }
    public void setLeaveApplicationId(UUID leaveApplicationId) { this.leaveApplicationId = leaveApplicationId; }
    public int getApprovalLevel() { return approvalLevel; }
    public void setApprovalLevel(int approvalLevel) { this.approvalLevel = approvalLevel; }
    public UUID getApproverUserId() { return approverUserId; }
    public void setApproverUserId(UUID approverUserId) { this.approverUserId = approverUserId; }
    public LeaveEnums.LeaveApprovalDecision getDecision() { return decision; }
    public void setDecision(LeaveEnums.LeaveApprovalDecision decision) { this.decision = decision; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public Instant getDecidedAtUtc() { return decidedAtUtc; }
    public void setDecidedAtUtc(Instant decidedAtUtc) { this.decidedAtUtc = decidedAtUtc; }
}
