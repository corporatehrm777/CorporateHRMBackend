package com.hrm.api.expenses.domain;

public final class ExpenseEnums {

    private ExpenseEnums() {}

    /** Draft -> Submitted -> (ManagerApproved) -> Approved -> Reimbursed; Rejected and Cancelled are final. */
    public enum ClaimStatus { Draft, Submitted, ManagerApproved, Approved, Rejected, Reimbursed, Cancelled }
}
