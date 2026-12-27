package com.hrm.api.attendance.repository;

import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.attendance.domain.AttendanceRegularizationRequest;

import java.util.List;
import java.util.UUID;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRegularizationRequestRepository extends JpaRepository<AttendanceRegularizationRequest, UUID> {
    long countByTenantIdAndStatusIn(UUID tenantId, List<AttendanceEnums.RegularizationStatus> statuses);

    Optional<AttendanceRegularizationRequest> findByIdAndTenantId(UUID id, UUID tenantId);

    List<AttendanceRegularizationRequest> findByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId, Pageable pageable);

    List<AttendanceRegularizationRequest> findByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(
        UUID tenantId, Collection<UUID> employeeIds, Pageable pageable);
}
