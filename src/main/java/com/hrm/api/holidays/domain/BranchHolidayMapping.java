package com.hrm.api.holidays.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(name = "branch_holiday_mappings", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "branch_id", "holiday_calendar_id"}))
public class BranchHolidayMapping extends TenantScopedEntity {

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "holiday_calendar_id", nullable = false)
    private UUID holidayCalendarId;

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public UUID getHolidayCalendarId() { return holidayCalendarId; }
    public void setHolidayCalendarId(UUID holidayCalendarId) { this.holidayCalendarId = holidayCalendarId; }
}
