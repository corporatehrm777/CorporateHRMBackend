package com.hrm.api.payroll.repository;

import com.hrm.api.payroll.domain.PayrollEnums.PayrollRunStatus;
import com.hrm.api.payroll.domain.PayrollRun;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, UUID> {

    Optional<PayrollRun> findByIdAndTenantId(UUID id, UUID tenantId);

    List<PayrollRun> findAllByTenantIdOrderByYearDescMonthDesc(UUID tenantId);

    List<PayrollRun> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    boolean existsByTenantIdAndYearAndMonth(UUID tenantId, int year, int month);

    /** Locked runs covering a date stop retroactive salary edits from rewriting paid history. */
    boolean existsByTenantIdAndStatusInAndPeriodEndGreaterThanEqual(UUID tenantId, Collection<PayrollRunStatus> statuses, LocalDate date);
}
