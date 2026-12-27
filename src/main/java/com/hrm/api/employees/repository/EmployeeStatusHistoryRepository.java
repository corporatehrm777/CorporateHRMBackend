package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.EmployeeStatusHistory;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeStatusHistoryRepository extends JpaRepository<EmployeeStatusHistory, UUID> {
    List<EmployeeStatusHistory> findAllByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(UUID tenantId, UUID employeeId);
}
