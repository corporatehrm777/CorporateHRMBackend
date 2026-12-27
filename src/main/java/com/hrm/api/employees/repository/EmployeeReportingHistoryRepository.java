package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.EmployeeReportingHistory;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeReportingHistoryRepository extends JpaRepository<EmployeeReportingHistory, UUID> {
    List<EmployeeReportingHistory> findAllByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(UUID tenantId, UUID employeeId);
}
