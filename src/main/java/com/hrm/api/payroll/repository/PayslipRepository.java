package com.hrm.api.payroll.repository;

import com.hrm.api.payroll.domain.Payslip;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PayslipRepository extends JpaRepository<Payslip, UUID> {

    Optional<Payslip> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Payslip> findAllByTenantIdAndPayrollRunIdOrderByEmployeeNameAsc(UUID tenantId, UUID payrollRunId);

    List<Payslip> findAllByTenantIdAndEmployeeIdAndPayrollRunIdIn(UUID tenantId, UUID employeeId, Collection<UUID> runIds);

    @Query("select p.id from Payslip p where p.tenantId = :tenantId and p.payrollRunId = :runId")
    List<UUID> findIdsByRun(@Param("tenantId") UUID tenantId, @Param("runId") UUID runId);

    @Modifying
    @Query("delete from Payslip p where p.tenantId = :tenantId and p.payrollRunId = :runId")
    int deleteAllForRun(@Param("tenantId") UUID tenantId, @Param("runId") UUID runId);
}
