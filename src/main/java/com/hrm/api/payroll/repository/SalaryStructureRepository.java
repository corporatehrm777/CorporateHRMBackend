package com.hrm.api.payroll.repository;

import com.hrm.api.payroll.domain.SalaryStructure;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, UUID> {

    Optional<SalaryStructure> findByIdAndTenantId(UUID id, UUID tenantId);

    List<SalaryStructure> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    List<SalaryStructure> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(UUID tenantId, String code, UUID id);
}
