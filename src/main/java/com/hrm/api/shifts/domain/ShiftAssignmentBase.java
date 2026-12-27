package com.hrm.api.shifts.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.LocalDate;
import java.util.UUID;

/** Columns shared by the four assignment levels (SRS 6.2, 6.4). */
@MappedSuperclass
public abstract class ShiftAssignmentBase extends TenantScopedEntity implements ShiftAssignmentRule {

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "rotation_id")
    private UUID rotationId;

    @Column(name = "shift_policy_id")
    private UUID shiftPolicyId;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    /** Sets the branch, department or employee this assignment targets. */
    public abstract void setTargetId(UUID targetId);

    @Override public UUID getShiftId() { return shiftId; }
    public void setShiftId(UUID shiftId) { this.shiftId = shiftId; }
    @Override public UUID getRotationId() { return rotationId; }
    public void setRotationId(UUID rotationId) { this.rotationId = rotationId; }
    @Override public UUID getShiftPolicyId() { return shiftPolicyId; }
    public void setShiftPolicyId(UUID shiftPolicyId) { this.shiftPolicyId = shiftPolicyId; }
    @Override public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    @Override public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }
    @Override public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
