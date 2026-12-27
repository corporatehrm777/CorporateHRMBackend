package com.hrm.api.attendance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "attendance_details", indexes = @Index(name = "ix_attendance_details_record_seq", columnList = "attendance_record_id, sequence_order"))
public class AttendanceDetail extends TenantScopedEntity {

    @Column(name = "attendance_record_id", nullable = false)
    private UUID attendanceRecordId;

    @Column(name = "sequence_order", nullable = false)
    private int sequenceOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "interval_type", nullable = false, length = 24)
    private AttendanceEnums.AttendanceIntervalType intervalType;

    @Column(name = "start_utc", nullable = false)
    private Instant startUtc;

    @Column(name = "end_utc")
    private Instant endUtc;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "notes", length = 300)
    private String notes;

    public UUID getAttendanceRecordId() { return attendanceRecordId; }
    public void setAttendanceRecordId(UUID attendanceRecordId) { this.attendanceRecordId = attendanceRecordId; }
    public int getSequenceOrder() { return sequenceOrder; }
    public void setSequenceOrder(int sequenceOrder) { this.sequenceOrder = sequenceOrder; }
    public AttendanceEnums.AttendanceIntervalType getIntervalType() { return intervalType; }
    public void setIntervalType(AttendanceEnums.AttendanceIntervalType intervalType) { this.intervalType = intervalType; }
    public Instant getStartUtc() { return startUtc; }
    public void setStartUtc(Instant startUtc) { this.startUtc = startUtc; }
    public Instant getEndUtc() { return endUtc; }
    public void setEndUtc(Instant endUtc) { this.endUtc = endUtc; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
