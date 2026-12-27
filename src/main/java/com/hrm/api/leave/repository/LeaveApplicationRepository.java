package com.hrm.api.leave.repository;

import com.hrm.api.leave.domain.LeaveApplication;
import com.hrm.api.leave.domain.LeaveEnums;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveApplicationRepository extends JpaRepository<LeaveApplication, UUID> {
    Optional<LeaveApplication> findByIdAndTenantId(UUID id, UUID tenantId);
    List<LeaveApplication> findByTenantIdOrderByAppliedAtUtcDesc(UUID tenantId);
    List<LeaveApplication> findByTenantIdAndEmployeeIdOrderByAppliedAtUtcDesc(UUID tenantId, UUID employeeId);
    List<LeaveApplication> findByTenantIdAndEmployeeIdInOrderByAppliedAtUtcDesc(
        UUID tenantId, Collection<UUID> employeeIds, Pageable pageable);
    List<LeaveApplication> findByTenantIdAndEmployeeIdAndStatusInAndToDateGreaterThanEqualAndFromDateLessThanEqual(
        UUID tenantId, UUID employeeId, Collection<LeaveEnums.LeaveApplicationStatus> statuses,
        LocalDate fromDate, LocalDate toDate);
    long countByTenantIdAndStatusIn(UUID tenantId, Collection<LeaveEnums.LeaveApplicationStatus> statuses);

    List<LeaveApplication> findByTenantIdOrderByAppliedAtUtcDesc(UUID tenantId, Pageable pageable);

    List<LeaveApplication> findByTenantIdAndStatusAndEmployeeIdInAndToDateGreaterThanEqualAndFromDateLessThanEqual(
        UUID tenantId, LeaveEnums.LeaveApplicationStatus status, Collection<UUID> employeeIds, LocalDate from, LocalDate to);

    List<LeaveApplication> findByTenantIdAndToDateGreaterThanEqualAndFromDateLessThanEqualOrderByFromDateDesc(
        UUID tenantId, LocalDate from, LocalDate to);
}
