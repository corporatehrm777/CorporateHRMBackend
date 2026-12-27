package com.hrm.api.expenses.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "expense_items", indexes = @Index(name = "ix_expense_items_claim", columnList = "tenant_id, expense_claim_id"))
public class ExpenseItem extends TenantScopedEntity {

    @Column(name = "expense_claim_id", nullable = false)
    private UUID expenseClaimId;

    @Column(name = "expense_category_id", nullable = false)
    private UUID expenseCategoryId;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(name = "description", nullable = false, length = 500)
    private String description = "";

    @Column(name = "receipt_storage_key", length = 500)
    private String receiptStorageKey;

    @Column(name = "receipt_file_name", length = 255)
    private String receiptFileName;

    @Column(name = "receipt_content_type", length = 120)
    private String receiptContentType;

    public UUID getExpenseClaimId() { return expenseClaimId; }
    public void setExpenseClaimId(UUID expenseClaimId) { this.expenseClaimId = expenseClaimId; }
    public UUID getExpenseCategoryId() { return expenseCategoryId; }
    public void setExpenseCategoryId(UUID expenseCategoryId) { this.expenseCategoryId = expenseCategoryId; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getReceiptStorageKey() { return receiptStorageKey; }
    public void setReceiptStorageKey(String receiptStorageKey) { this.receiptStorageKey = receiptStorageKey; }
    public String getReceiptFileName() { return receiptFileName; }
    public void setReceiptFileName(String receiptFileName) { this.receiptFileName = receiptFileName; }
    public String getReceiptContentType() { return receiptContentType; }
    public void setReceiptContentType(String receiptContentType) { this.receiptContentType = receiptContentType; }
}
