package com.hrm.api.expenses.repository;

import com.hrm.api.expenses.domain.ExpenseCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, UUID> {

    Optional<ExpenseCategory> findByIdAndTenantId(UUID id, UUID tenantId);

    List<ExpenseCategory> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(UUID tenantId, String code, UUID id);
}
