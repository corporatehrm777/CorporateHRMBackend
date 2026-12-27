package com.hrm.api.attendance.domain;

public final class AttendanceEnums {
    private AttendanceEnums() {}

    public enum PunchEventType { In, Out, BreakOut, BreakIn }
    public enum AttendanceStatus { Present, Absent, HalfDay, WeeklyOff, Holiday, Leave, WorkFromHome, OnDuty, MissingPunch, AttendanceException }
    public enum RegularizationStatus { Pending, ManagerApproved, Approved, Rejected, Cancelled }
    public enum AttendanceIntervalType { Work, Break, Invalid }
}
