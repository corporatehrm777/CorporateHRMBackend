package com.hrm.api.payroll.repository;

import com.hrm.api.payroll.domain.SalaryComponent;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalaryComponentRepository extends JpaRepository<SalaryComponent, UUID> {

    List<SalaryComponent> findAllByTenantIdAndSalaryStructureIdInOrderBySortOrderAsc(UUID tenantId, Collection<UUID> structureIds);

    @Modifying
    @Query("delete from SalaryComponent c where c.tenantId = :tenantId and c.salaryStructureId = :structureId")
    int deleteAllForStructure(@Param("tenantId") UUID tenantId, @Param("structureId") UUID structureId);
}
