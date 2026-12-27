package com.hrm.api.expenses.repository;

import com.hrm.api.expenses.domain.ExpenseClaim;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseClaimRepository extends JpaRepository<ExpenseClaim, UUID> {

    Optional<ExpenseClaim> findByIdAndTenantId(UUID id, UUID tenantId);

    List<ExpenseClaim> findAllByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId, Pageable pageable);

    List<ExpenseClaim> findAllByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(UUID tenantId, Collection<UUID> employeeIds, Pageable pageable);
}
