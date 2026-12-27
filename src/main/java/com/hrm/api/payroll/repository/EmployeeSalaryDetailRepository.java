package com.hrm.api.payroll.repository;

import com.hrm.api.payroll.domain.EmployeeSalaryDetail;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeSalaryDetailRepository extends JpaRepository<EmployeeSalaryDetail, UUID> {

    Optional<EmployeeSalaryDetail> findByIdAndTenantId(UUID id, UUID tenantId);

    List<EmployeeSalaryDetail> findAllByTenantIdOrderByEffectiveFromDesc(UUID tenantId);

    List<EmployeeSalaryDetail> findAllByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(UUID tenantId, UUID employeeId);

    List<EmployeeSalaryDetail> findAllByTenantIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(UUID tenantId, LocalDate onOrBefore);

    boolean existsByTenantIdAndEmployeeIdAndEffectiveFrom(UUID tenantId, UUID employeeId, LocalDate effectiveFrom);
}
