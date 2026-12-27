package com.hrm.api.shifts.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "weekly_off_configurations", indexes = @Index(name = "ix_weekly_off_tenant_scope", columnList = "tenant_id, scope_level, scope_entity_id"))
public class WeeklyOffConfiguration extends TenantScopedEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_level", nullable = false, length = 32)
    private ShiftEnums.ShiftAssignmentLevel scopeLevel = ShiftEnums.ShiftAssignmentLevel.Company;

    @Column(name = "scope_entity_id")
    private UUID scopeEntityId;

    @Column(name = "sunday_off", nullable = false)
    private boolean sundayOff = true;

    @Column(name = "monday_off", nullable = false)
    private boolean mondayOff;

    @Column(name = "tuesday_off", nullable = false)
    private boolean tuesdayOff;

    @Column(name = "wednesday_off", nullable = false)
    private boolean wednesdayOff;

    @Column(name = "thursday_off", nullable = false)
    private boolean thursdayOff;

    @Column(name = "friday_off", nullable = false)
    private boolean fridayOff;

    @Column(name = "saturday_off", nullable = false)
    private boolean saturdayOff = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "alternate_saturday_pattern", nullable = false, length = 32)
    private ShiftEnums.AlternateSaturdayPattern alternateSaturdayPattern = ShiftEnums.AlternateSaturdayPattern.None;

    public ShiftEnums.ShiftAssignmentLevel getScopeLevel() { return scopeLevel; }
    public void setScopeLevel(ShiftEnums.ShiftAssignmentLevel scopeLevel) { this.scopeLevel = scopeLevel; }
    public UUID getScopeEntityId() { return scopeEntityId; }
    public void setScopeEntityId(UUID scopeEntityId) { this.scopeEntityId = scopeEntityId; }
    public boolean isSundayOff() { return sundayOff; }
    public void setSundayOff(boolean sundayOff) { this.sundayOff = sundayOff; }
    public boolean isMondayOff() { return mondayOff; }
    public void setMondayOff(boolean mondayOff) { this.mondayOff = mondayOff; }
    public boolean isTuesdayOff() { return tuesdayOff; }
    public void setTuesdayOff(boolean tuesdayOff) { this.tuesdayOff = tuesdayOff; }
    public boolean isWednesdayOff() { return wednesdayOff; }
    public void setWednesdayOff(boolean wednesdayOff) { this.wednesdayOff = wednesdayOff; }
    public boolean isThursdayOff() { return thursdayOff; }
    public void setThursdayOff(boolean thursdayOff) { this.thursdayOff = thursdayOff; }
    public boolean isFridayOff() { return fridayOff; }
    public void setFridayOff(boolean fridayOff) { this.fridayOff = fridayOff; }
    public boolean isSaturdayOff() { return saturdayOff; }
    public void setSaturdayOff(boolean saturdayOff) { this.saturdayOff = saturdayOff; }
    public ShiftEnums.AlternateSaturdayPattern getAlternateSaturdayPattern() { return alternateSaturdayPattern; }
    public void setAlternateSaturdayPattern(ShiftEnums.AlternateSaturdayPattern alternateSaturdayPattern) { this.alternateSaturdayPattern = alternateSaturdayPattern; }
}
