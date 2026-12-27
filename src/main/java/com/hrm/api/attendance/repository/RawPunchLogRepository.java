package com.hrm.api.attendance.repository;

import com.hrm.api.attendance.domain.RawPunchLog;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RawPunchLogRepository extends JpaRepository<RawPunchLog, UUID> {
    boolean existsByTenantIdAndDeduplicationHash(UUID tenantId, String hash);
    List<RawPunchLog> findAllByTenantId(UUID tenantId);
    List<RawPunchLog> findAllByTenantIdAndEmployeeIdInAndPunchTimestampUtcBetween(UUID tenantId, Collection<UUID> employeeIds, Instant from, Instant to);

    @Query("select p.deduplicationHash from RawPunchLog p where p.tenantId = :tenantId and p.deduplicationHash in :hashes")
    List<String> findExistingHashes(@Param("tenantId") UUID tenantId, @Param("hashes") Collection<String> hashes);

    List<RawPunchLog> findByTenantIdAndPunchTimestampUtcBetweenOrderByPunchTimestampUtcDesc(
        UUID tenantId, Instant from, Instant to, Pageable pageable);

    List<RawPunchLog> findByTenantIdAndEmployeeIdInAndPunchTimestampUtcBetweenOrderByPunchTimestampUtcDesc(
        UUID tenantId, Collection<UUID> employeeIds, Instant from, Instant to, Pageable pageable);

    /** Codes of unmapped punches, served by ix_raw_punches_tenant_emp_time (employee_id is null). */
    @Query("""
        select p.biometricEmployeeCode as code, count(p) as total, min(p.punchTimestampUtc) as firstSeen, max(p.punchTimestampUtc) as lastSeen
        from RawPunchLog p where p.tenantId = :tenantId and p.employeeId is null
        group by p.biometricEmployeeCode order by max(p.punchTimestampUtc) desc
        """)
    List<UnmappedCodeRow> summarizeUnmapped(@Param("tenantId") UUID tenantId, Pageable pageable);

    List<RawPunchLog> findByTenantIdAndEmployeeIdIsNullOrderByPunchTimestampUtcAsc(UUID tenantId, Pageable pageable);

    interface UnmappedCodeRow {
        String getCode();
        long getTotal();
        Instant getFirstSeen();
        Instant getLastSeen();
    }
}
