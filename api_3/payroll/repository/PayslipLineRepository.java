package com.hrm.api.payroll.repository;

import com.hrm.api.payroll.domain.PayslipLine;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PayslipLineRepository extends JpaRepository<PayslipLine, UUID> {

    List<PayslipLine> findAllByTenantIdAndPayslipIdOrderBySortOrderAsc(UUID tenantId, UUID payslipId);

    @Modifying
    @Query("delete from PayslipLine l where l.tenantId = :tenantId and l.payslipId in :payslipIds")
    int deleteAllForPayslips(@Param("tenantId") UUID tenantId, @Param("payslipIds") Collection<UUID> payslipIds);
}
