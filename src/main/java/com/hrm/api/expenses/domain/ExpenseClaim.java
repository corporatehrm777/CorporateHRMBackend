package com.hrm.api.expenses.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "expense_claims", indexes = {
    @Index(name = "ix_expense_claims_employee", columnList = "tenant_id, employee_id, status"),
    @Index(name = "ix_expense_claims_status", columnList = "tenant_id, status")
})
public class ExpenseClaim extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private ExpenseEnums.ClaimStatus status = ExpenseEnums.ClaimStatus.Draft;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode = "";

    @Column(name = "submitted_at_utc")
    private Instant submittedAtUtc;

    @Column(name = "manager_decided_by_user_id")
    private UUID managerDecidedByUserId;

    @Column(name = "manager_decided_at_utc")
    private Instant managerDecidedAtUtc;

    @Column(name = "finance_decided_by_user_id")
    private UUID financeDecidedByUserId;

    @Column(name = "finance_decided_at_utc")
    private Instant financeDecidedAtUtc;

    @Column(name = "decision_comments", length = 500)
    private String decisionComments;

    @Column(name = "reimbursed_at_utc")
    private Instant reimbursedAtUtc;

    @Column(name = "payment_reference", length = 120)
    private String paymentReference;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public ExpenseEnums.ClaimStatus getStatus() { return status; }
    public void setStatus(ExpenseEnums.ClaimStatus status) { this.status = status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public Instant getSubmittedAtUtc() { return submittedAtUtc; }
    public void setSubmittedAtUtc(Instant submittedAtUtc) { this.submittedAtUtc = submittedAtUtc; }
    public UUID getManagerDecidedByUserId() { return managerDecidedByUserId; }
    public void setManagerDecidedByUserId(UUID managerDecidedByUserId) { this.managerDecidedByUserId = managerDecidedByUserId; }
    public Instant getManagerDecidedAtUtc() { return managerDecidedAtUtc; }
    public void setManagerDecidedAtUtc(Instant managerDecidedAtUtc) { this.managerDecidedAtUtc = managerDecidedAtUtc; }
    public UUID getFinanceDecidedByUserId() { return financeDecidedByUserId; }
    public void setFinanceDecidedByUserId(UUID financeDecidedByUserId) { this.financeDecidedByUserId = financeDecidedByUserId; }
    public Instant getFinanceDecidedAtUtc() { return financeDecidedAtUtc; }
    public void setFinanceDecidedAtUtc(Instant financeDecidedAtUtc) { this.financeDecidedAtUtc = financeDecidedAtUtc; }
    public String getDecisionComments() { return decisionComments; }
    public void setDecisionComments(String decisionComments) { this.decisionComments = decisionComments; }
    public Instant getReimbursedAtUtc() { return reimbursedAtUtc; }
    public void setReimbursedAtUtc(Instant reimbursedAtUtc) { this.reimbursedAtUtc = reimbursedAtUtc; }
    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
}
