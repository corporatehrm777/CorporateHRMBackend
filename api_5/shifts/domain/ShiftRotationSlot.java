package com.hrm.api.shifts.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

/** One day of a rotation cycle; {@code shiftId == null} marks a rest day. */
@Entity
@Table(name = "shift_rotation_slots",
    uniqueConstraints = @UniqueConstraint(columnNames = {"rotation_id", "slot_index"}),
    indexes = @Index(name = "ix_rotation_slots_tenant_rotation", columnList = "tenant_id, rotation_id"))
public class ShiftRotationSlot extends TenantScopedEntity {

    @Column(name = "rotation_id", nullable = false)
    private UUID rotationId;

    @Column(name = "slot_index", nullable = false)
    private int slotIndex;

    @Column(name = "shift_id")
    private UUID shiftId;

    public UUID getRotationId() { return rotationId; }
    public void setRotationId(UUID rotationId) { this.rotationId = rotationId; }
    public int getSlotIndex() { return slotIndex; }
    public void setSlotIndex(int slotIndex) { this.slotIndex = slotIndex; }
    public UUID getShiftId() { return shiftId; }
    public void setShiftId(UUID shiftId) { this.shiftId = shiftId; }
}
