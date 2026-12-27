package com.hrm.api.leave.repository;

import com.hrm.api.leave.domain.LeaveTransaction;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveTransactionRepository extends JpaRepository<LeaveTransaction, UUID> {

    boolean existsByTenantIdAndEmployeeIdAndLeaveTypeIdAndAccrualPeriod(UUID tenantId, UUID employeeId, UUID leaveTypeId, String accrualPeriod);
    List<LeaveTransaction> findByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId);
    List<LeaveTransaction> findByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(
        UUID tenantId, Collection<UUID> employeeIds, Pageable pageable);

    List<LeaveTransaction> findByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId, Pageable pageable);
}
