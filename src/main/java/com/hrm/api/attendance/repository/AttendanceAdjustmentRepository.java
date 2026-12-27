package com.hrm.api.attendance.repository;

import com.hrm.api.attendance.domain.AttendanceAdjustment;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceAdjustmentRepository extends JpaRepository<AttendanceAdjustment, UUID> {
    List<AttendanceAdjustment> findAllByTenantIdAndAttendanceRecordIdOrderByApprovedAtUtcDesc(UUID tenantId, UUID attendanceRecordId);
}
