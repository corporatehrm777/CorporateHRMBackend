package com.hrm.api.shifts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "branch_shift_assignments", indexes = {
    @Index(name = "ix_branch_shift_tenant_branch_active", columnList = "tenant_id, branch_id, is_active"),
    @Index(name = "ix_branch_shift_tenant_from", columnList = "tenant_id, effective_from")
})
public class BranchShiftAssignment extends ShiftAssignmentBase {

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }

    @Override
    public UUID getTargetId() {
        return branchId;
    }

    @Override
    public void setTargetId(UUID targetId) {
        this.branchId = targetId;
    }
}
