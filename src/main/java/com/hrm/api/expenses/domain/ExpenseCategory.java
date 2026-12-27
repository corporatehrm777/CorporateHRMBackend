package com.hrm.api.expenses.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "expense_categories", uniqueConstraints = @UniqueConstraint(name = "ux_expense_categories_code", columnNames = {"tenant_id", "code"}))
public class ExpenseCategory extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "name", nullable = false, length = 120)
    private String name = "";

    /** Maximum total of this category in one claim; null = no limit. */
    @Column(name = "claim_limit", precision = 12, scale = 2)
    private BigDecimal claimLimit;

    @Column(name = "requires_receipt", nullable = false)
    private boolean requiresReceipt = true;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getClaimLimit() { return claimLimit; }
    public void setClaimLimit(BigDecimal claimLimit) { this.claimLimit = claimLimit; }
    public boolean isRequiresReceipt() { return requiresReceipt; }
    public void setRequiresReceipt(boolean requiresReceipt) { this.requiresReceipt = requiresReceipt; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
