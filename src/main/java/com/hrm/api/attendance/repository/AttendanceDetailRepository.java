package com.hrm.api.attendance.repository;

import com.hrm.api.attendance.domain.AttendanceDetail;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceDetailRepository extends JpaRepository<AttendanceDetail, UUID> {
    List<AttendanceDetail> findAllByAttendanceRecordIdOrderBySequenceOrderAsc(UUID recordId);
    List<AttendanceDetail> findAllByAttendanceRecordIdIn(Collection<UUID> recordIds);

    @Modifying
    @Query("delete from AttendanceDetail d where d.attendanceRecordId in :recordIds")
    int deleteAllByRecordIds(@Param("recordIds") Collection<UUID> recordIds);
}
