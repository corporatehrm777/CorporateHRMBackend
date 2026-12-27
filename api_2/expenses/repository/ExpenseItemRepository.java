package com.hrm.api.expenses.repository;

import com.hrm.api.expenses.domain.ExpenseItem;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseItemRepository extends JpaRepository<ExpenseItem, UUID> {

    List<ExpenseItem> findAllByTenantIdAndExpenseClaimIdInOrderByExpenseDateAsc(UUID tenantId, Collection<UUID> claimIds);

    Optional<ExpenseItem> findByIdAndTenantIdAndExpenseClaimId(UUID id, UUID tenantId, UUID expenseClaimId);
}
