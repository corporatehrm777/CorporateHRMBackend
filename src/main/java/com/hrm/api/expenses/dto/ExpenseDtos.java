package com.hrm.api.expenses.dto;

import com.hrm.api.expenses.domain.ExpenseEnums;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ExpenseDtos {

    private ExpenseDtos() {}

    public record ExpenseCategoryDto(UUID id, String code, String name, BigDecimal claimLimit, boolean requiresReceipt, boolean isActive) {}

    public record SaveExpenseCategoryRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 120) String name,
        @DecimalMin("0.01") @DecimalMax("100000000") BigDecimal claimLimit,
        boolean requiresReceipt,
        boolean isActive
    ) {}

    public record ExpenseItemDto(
        UUID id,
        UUID expenseCategoryId,
        String categoryName,
        LocalDate expenseDate,
        BigDecimal amount,
        String description,
        String receiptFileName,
        boolean receiptRequired
    ) {}

    public record ExpenseClaimDto(
        UUID id,
        UUID employeeId,
        String employeeName,
        String title,
        ExpenseEnums.ClaimStatus status,
        BigDecimal totalAmount,
        String currencyCode,
        Instant submittedAtUtc,
        String managerDecidedByName,
        Instant managerDecidedAtUtc,
        String financeDecidedByName,
        Instant financeDecidedAtUtc,
        String decisionComments,
        Instant reimbursedAtUtc,
        String paymentReference,
        List<ExpenseItemDto> items
    ) {}

    /** {@code id} keeps an existing item (and its receipt); omit it for a new item. */
    public record SaveExpenseItemRequest(
        UUID id,
        @NotNull UUID expenseCategoryId,
        @NotNull @PastOrPresent LocalDate expenseDate,
        @NotNull @DecimalMin("0.01") @DecimalMax("100000000") BigDecimal amount,
        @NotBlank @Size(max = 500) String description
    ) {}

    /** The submitted items become the claim's items while it is a draft; missing items are removed. */
    public record SaveExpenseClaimRequest(
        @NotBlank @Size(max = 200) String title,
        @NotEmpty @Size(max = 100) List<@Valid SaveExpenseItemRequest> items
    ) {}

    public record DecideExpenseClaimRequest(boolean approve, @Size(max = 500) String comments) {}

    public record ReimburseExpenseClaimRequest(@NotBlank @Size(max = 120) String paymentReference) {}
}
