package com.hrm.api.shifts.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "shifts", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "code"}),
    indexes = @Index(name = "ix_shifts_tenant_start", columnList = "tenant_id, start_time"))
public class Shift extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "grace_period_minutes", nullable = false)
    private int gracePeriodMinutes;

    @Column(name = "break_duration_minutes", nullable = false)
    private int breakDurationMinutes;

    @Column(name = "expected_working_hours", nullable = false, precision = 5, scale = 2)
    private BigDecimal expectedWorkingHours;

    @Column(name = "min_hours_full_day", nullable = false, precision = 5, scale = 2)
    private BigDecimal minHoursFullDay;

    @Column(name = "min_hours_half_day", nullable = false, precision = 5, scale = 2)
    private BigDecimal minHoursHalfDay;

    @Column(name = "min_hours_absent_threshold", nullable = false, precision = 5, scale = 2)
    private BigDecimal minHoursAbsentThreshold;

    @Column(name = "is_overnight", nullable = false)
    private boolean isOvernight;


    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public int getGracePeriodMinutes() { return gracePeriodMinutes; }
    public void setGracePeriodMinutes(int gracePeriodMinutes) { this.gracePeriodMinutes = gracePeriodMinutes; }
    public int getBreakDurationMinutes() { return breakDurationMinutes; }
    public void setBreakDurationMinutes(int breakDurationMinutes) { this.breakDurationMinutes = breakDurationMinutes; }
    public BigDecimal getExpectedWorkingHours() { return expectedWorkingHours; }
    public void setExpectedWorkingHours(BigDecimal expectedWorkingHours) { this.expectedWorkingHours = expectedWorkingHours; }
    public BigDecimal getMinHoursFullDay() { return minHoursFullDay; }
    public void setMinHoursFullDay(BigDecimal minHoursFullDay) { this.minHoursFullDay = minHoursFullDay; }
    public BigDecimal getMinHoursHalfDay() { return minHoursHalfDay; }
    public void setMinHoursHalfDay(BigDecimal minHoursHalfDay) { this.minHoursHalfDay = minHoursHalfDay; }
    public BigDecimal getMinHoursAbsentThreshold() { return minHoursAbsentThreshold; }
    public void setMinHoursAbsentThreshold(BigDecimal minHoursAbsentThreshold) { this.minHoursAbsentThreshold = minHoursAbsentThreshold; }
    public boolean isOvernight() { return isOvernight; }
    public void setOvernight(boolean overnight) { isOvernight = overnight; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
