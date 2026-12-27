package com.hrm.api.performance.domain;

public final class PerformanceEnums {

    private PerformanceEnums() {}

    public enum CycleStatus { Draft, Active, Closed }

    public enum GoalStatus { NotStarted, InProgress, Completed, Cancelled }

    /** Self review first, then the reviewer (reporting manager, or HR when there is none). */
    public enum ReviewStatus { PendingSelf, PendingManager, Completed }
}
