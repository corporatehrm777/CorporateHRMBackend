package com.hrm.api.shifts.domain;

public final class ShiftEnums {

    private ShiftEnums() {}

    public enum ShiftAssignmentLevel { Company, Branch, Department, Employee }
    /** Selects whether an assignment points to one fixed shift or a repeating rotation. */
    public enum AssignmentScheduleType { Shift, Rotation }

    public enum AlternateSaturdayPattern { None, SecondAndFourth, OddSaturdays }

    /** Status for days whose net hours fall between the absent threshold and the half-day minimum (SRS 5.9). */
    public enum ShortDayStatus { HalfDay, Absent, AttendanceException }
}
