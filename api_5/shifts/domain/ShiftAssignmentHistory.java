package com.hrm.api.shifts.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "shift_assignment_history", indexes = @Index(name = "ix_shift_history_tenant_created", columnList = "tenant_id, created_at_utc"))
public class ShiftAssignmentHistory extends TenantScopedEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_level", nullable = false, length = 32)
    private ShiftEnums.ShiftAssignmentLevel assignmentLevel;

    @Column(name = "target_entity_id")
    private UUID targetEntityId;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "rotation_id")
    private UUID rotationId;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "action", nullable = false, length = 64)
    private String action = "Assigned";

    public ShiftEnums.ShiftAssignmentLevel getAssignmentLevel() { return assignmentLevel; }
    public void setAssignmentLevel(ShiftEnums.ShiftAssignmentLevel assignmentLevel) { this.assignmentLevel = assignmentLevel; }
    public UUID getTargetEntityId() { return targetEntityId; }
    public void setTargetEntityId(UUID targetEntityId) { this.targetEntityId = targetEntityId; }
    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getShiftId() { return shiftId; }
    public UUID getRotationId() { return rotationId; }
    public void setRotationId(UUID rotationId) { this.rotationId = rotationId; }
    public void setShiftId(UUID shiftId) { this.shiftId = shiftId; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
}
