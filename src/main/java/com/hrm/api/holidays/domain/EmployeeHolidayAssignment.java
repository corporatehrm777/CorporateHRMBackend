package com.hrm.api.holidays.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "employee_holiday_assignments", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "employee_id", "holiday_id"}))
public class EmployeeHolidayAssignment extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "holiday_id", nullable = false)
    private UUID holidayId;

    @Column(name = "selected_at_utc", nullable = false)
    private Instant selectedAtUtc = Instant.now();

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getHolidayId() { return holidayId; }
    public void setHolidayId(UUID holidayId) { this.holidayId = holidayId; }
    public Instant getSelectedAtUtc() { return selectedAtUtc; }
    public void setSelectedAtUtc(Instant selectedAtUtc) { this.selectedAtUtc = selectedAtUtc; }
}
