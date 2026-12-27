package com.hrm.api.holidays.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "holiday_calendars", indexes = @Index(name = "ix_holiday_calendars_tenant_year_active", columnList = "tenant_id, calendar_year, is_active"))
public class HolidayCalendar extends TenantScopedEntity {

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "calendar_year", nullable = false)
    private int year;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 24)
    private HolidayEnums.HolidayScopeType scopeType = HolidayEnums.HolidayScopeType.CompanyWide;

    @Column(name = "state_id")
    private UUID stateId;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public HolidayEnums.HolidayScopeType getScopeType() { return scopeType; }
    public void setScopeType(HolidayEnums.HolidayScopeType scopeType) { this.scopeType = scopeType; }
    public UUID getStateId() { return stateId; }
    public void setStateId(UUID stateId) { this.stateId = stateId; }
    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
