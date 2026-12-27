package com.hrm.api.attendance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "attendance_records",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "employee_id", "attendance_date"}),
    indexes = @Index(name = "ix_attendance_tenant_date_status", columnList = "tenant_id, attendance_date, status"))
public class AttendanceRecord extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "shift_name_snapshot", length = 150)
    private String shiftNameSnapshot = "";

    @Column(name = "first_punch_in_utc")
    private Instant firstPunchInUtc;

    @Column(name = "last_punch_out_utc")
    private Instant lastPunchOutUtc;

    @Column(name = "gross_minutes", nullable = false)
    private int grossMinutes;

    @Column(name = "break_minutes", nullable = false)
    private int breakMinutes;

    @Column(name = "net_working_minutes", nullable = false)
    private int netWorkingMinutes;

    @Column(name = "late_minutes", nullable = false)
    private int lateMinutes;

    @Column(name = "early_departure_minutes", nullable = false)
    private int earlyDepartureMinutes;

    @Column(name = "overtime_minutes", nullable = false)
    private int overtimeMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private AttendanceEnums.AttendanceStatus status = AttendanceEnums.AttendanceStatus.Absent;

    @Column(name = "is_late_arrival", nullable = false)
    private boolean isLateArrival;

    @Column(name = "is_early_departure", nullable = false)
    private boolean isEarlyDeparture;

    @Column(name = "has_missing_punch", nullable = false)
    private boolean hasMissingPunch;

    @Column(name = "has_invalid_sequence", nullable = false)
    private boolean hasInvalidSequence;

    @Column(name = "has_configuration_exception", nullable = false)
    private boolean hasConfigurationException;

    @Column(name = "exception_notes", length = 500)
    private String exceptionNotes;

    @Column(name = "is_finalized", nullable = false)
    private boolean isFinalized;

    @Column(name = "finalized_at_utc")
    private Instant finalizedAtUtc;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }
    public UUID getShiftId() { return shiftId; }
    public void setShiftId(UUID shiftId) { this.shiftId = shiftId; }
    public String getShiftNameSnapshot() { return shiftNameSnapshot; }
    public void setShiftNameSnapshot(String shiftNameSnapshot) { this.shiftNameSnapshot = shiftNameSnapshot; }
    public Instant getFirstPunchInUtc() { return firstPunchInUtc; }
    public void setFirstPunchInUtc(Instant firstPunchInUtc) { this.firstPunchInUtc = firstPunchInUtc; }
    public Instant getLastPunchOutUtc() { return lastPunchOutUtc; }
    public void setLastPunchOutUtc(Instant lastPunchOutUtc) { this.lastPunchOutUtc = lastPunchOutUtc; }
    public int getGrossMinutes() { return grossMinutes; }
    public void setGrossMinutes(int grossMinutes) { this.grossMinutes = grossMinutes; }
    public int getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(int breakMinutes) { this.breakMinutes = breakMinutes; }
    public int getNetWorkingMinutes() { return netWorkingMinutes; }
    public void setNetWorkingMinutes(int netWorkingMinutes) { this.netWorkingMinutes = netWorkingMinutes; }
    public int getLateMinutes() { return lateMinutes; }
    public void setLateMinutes(int lateMinutes) { this.lateMinutes = lateMinutes; }
    public int getEarlyDepartureMinutes() { return earlyDepartureMinutes; }
    public void setEarlyDepartureMinutes(int earlyDepartureMinutes) { this.earlyDepartureMinutes = earlyDepartureMinutes; }
    public int getOvertimeMinutes() { return overtimeMinutes; }
    public void setOvertimeMinutes(int overtimeMinutes) { this.overtimeMinutes = overtimeMinutes; }
    public AttendanceEnums.AttendanceStatus getStatus() { return status; }
    public void setStatus(AttendanceEnums.AttendanceStatus status) { this.status = status; }
    public boolean isLateArrival() { return isLateArrival; }
    public void setLateArrival(boolean lateArrival) { isLateArrival = lateArrival; }
    public boolean isEarlyDeparture() { return isEarlyDeparture; }
    public void setEarlyDeparture(boolean earlyDeparture) { isEarlyDeparture = earlyDeparture; }
    public boolean isHasMissingPunch() { return hasMissingPunch; }
    public void setHasMissingPunch(boolean hasMissingPunch) { this.hasMissingPunch = hasMissingPunch; }
    public boolean isHasInvalidSequence() { return hasInvalidSequence; }
    public void setHasInvalidSequence(boolean hasInvalidSequence) { this.hasInvalidSequence = hasInvalidSequence; }
    public boolean isHasConfigurationException() { return hasConfigurationException; }
    public void setHasConfigurationException(boolean hasConfigurationException) { this.hasConfigurationException = hasConfigurationException; }
    public String getExceptionNotes() { return exceptionNotes; }
    public void setExceptionNotes(String exceptionNotes) { this.exceptionNotes = exceptionNotes; }
    public boolean isFinalized() { return isFinalized; }
    public void setFinalized(boolean finalized) { isFinalized = finalized; }
    public Instant getFinalizedAtUtc() { return finalizedAtUtc; }
    public void setFinalizedAtUtc(Instant finalizedAtUtc) { this.finalizedAtUtc = finalizedAtUtc; }
}
