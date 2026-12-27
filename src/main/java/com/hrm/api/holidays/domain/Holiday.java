package com.hrm.api.holidays.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "holidays", indexes = @Index(name = "ix_holidays_tenant_calendar_date", columnList = "tenant_id, holiday_calendar_id, holiday_date"))
public class Holiday extends TenantScopedEntity {

    @Column(name = "holiday_calendar_id", nullable = false)
    private UUID holidayCalendarId;

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "holiday_date", nullable = false)
    private LocalDate holidayDate;

    @Column(name = "is_optional", nullable = false)
    private boolean isOptional;

    @Column(name = "description", length = 400)
    private String description = "";

    public UUID getHolidayCalendarId() { return holidayCalendarId; }
    public void setHolidayCalendarId(UUID holidayCalendarId) { this.holidayCalendarId = holidayCalendarId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getHolidayDate() { return holidayDate; }
    public void setHolidayDate(LocalDate holidayDate) { this.holidayDate = holidayDate; }
    public boolean isOptional() { return isOptional; }
    public void setOptional(boolean optional) { isOptional = optional; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
