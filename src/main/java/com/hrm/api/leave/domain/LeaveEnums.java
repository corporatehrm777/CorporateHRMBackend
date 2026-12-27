package com.hrm.api.leave.domain;

public final class LeaveEnums {
    private LeaveEnums() {}

    public enum LeaveAccrualFrequency { Annual, Monthly }
    public enum LeaveApprovalLevels { ManagerOnly, ManagerThenHr, HrOnly }
    public enum LeaveApplicationStatus { PendingManager, PendingHr, Approved, Rejected, Cancelled }
    public enum LeaveApprovalDecision { Approved, Rejected }
    public enum LeaveTransactionType { Accrual, CarryForward, Hold, Debit, ReleaseHold, Reversal, ManualAdjustment }
}
