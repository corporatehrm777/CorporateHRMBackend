package com.hrm.api.attendance.repository;

import com.hrm.api.attendance.domain.AttendanceRecord;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.hrm.api.attendance.domain.AttendanceEnums;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import com.hrm.api.shared.persistence.IdCount;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, UUID> {
    Optional<AttendanceRecord> findByTenantIdAndEmployeeIdAndAttendanceDate(UUID tenantId, UUID employeeId, LocalDate date);
    List<AttendanceRecord> findAllByTenantIdAndAttendanceDateBetween(UUID tenantId, LocalDate from, LocalDate to);
    List<AttendanceRecord> findAllByTenantIdAndEmployeeIdInAndAttendanceDateBetween(UUID tenantId, Collection<UUID> employeeIds, LocalDate from, LocalDate to);

    Optional<AttendanceRecord> findByIdAndTenantId(UUID id, UUID tenantId);

    /** DB-side filtered + paged list; served by the (tenant_id, attendance_date, ...) indexes. */
    @Query("""
        select r from AttendanceRecord r
        where r.tenantId = :tenantId and r.attendanceDate between :fromDate and :toDate
          and (:allEmployees = true or r.employeeId in :employeeIds)
          and (:status is null or r.status = :status)
        """)
    Page<AttendanceRecord> search(
        @Param("tenantId") UUID tenantId, @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate,
        @Param("allEmployees") boolean allEmployees, @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("status") AttendanceEnums.AttendanceStatus status, Pageable pageable);

    /** Late arrivals per employee in a date range (monthly late-limit escalation). */
    @Query("""
        select r.employeeId as id, count(r) as total from AttendanceRecord r
        where r.tenantId = :tenantId and r.employeeId in :employeeIds
          and r.attendanceDate between :fromDate and :toDate and r.isLateArrival = true
        group by r.employeeId
        """)
    List<IdCount> countLateArrivals(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds,
                                    @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    /** Locks open records of the period (finalization); returns the number of rows changed. */
    @Modifying
    @Query("""
        update AttendanceRecord r set r.isFinalized = true, r.finalizedAtUtc = :now
        where r.tenantId = :tenantId and r.attendanceDate between :fromDate and :toDate
          and r.isFinalized = false and r.employeeId in :employeeIds
        """)
    int finalize(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds,
                 @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate, @Param("now") java.time.Instant now);

    @Query("""
        select count(r) from AttendanceRecord r
        where r.tenantId = :tenantId and r.attendanceDate between :fromDate and :toDate and r.employeeId in :employeeIds
          and r.isFinalized = false
          and (r.hasMissingPunch = true or r.hasInvalidSequence = true or r.hasConfigurationException = true)
        """)
    long countOpenExceptions(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds,
                             @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
}
