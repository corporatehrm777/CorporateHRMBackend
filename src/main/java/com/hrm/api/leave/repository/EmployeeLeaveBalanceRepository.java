package com.hrm.api.leave.repository;

import com.hrm.api.leave.domain.EmployeeLeaveBalance;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeLeaveBalanceRepository extends JpaRepository<EmployeeLeaveBalance, UUID> {
    List<EmployeeLeaveBalance> findByTenantIdAndYear(UUID tenantId, int year);
    List<EmployeeLeaveBalance> findByTenantIdAndEmployeeIdAndYear(UUID tenantId, UUID employeeId, int year);
    Optional<EmployeeLeaveBalance> findByTenantIdAndEmployeeIdAndLeaveTypeIdAndYear(
        UUID tenantId, UUID employeeId, UUID leaveTypeId, int year);

    List<EmployeeLeaveBalance> findByTenantIdAndYearAndEmployeeIdIn(UUID tenantId, int year, Collection<UUID> employeeIds);
}
