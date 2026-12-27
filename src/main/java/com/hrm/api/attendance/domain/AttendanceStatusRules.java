package com.hrm.api.attendance.domain;

import com.hrm.api.attendance.domain.AttendanceEnums.AttendanceStatus;

/** Single definition of how attendance statuses roll up into KPIs (used by dashboards and payroll). */
public final class AttendanceStatusRules {

    private AttendanceStatusRules() {}

    public static boolean countsAsPresent(AttendanceStatus s) {
        return s == AttendanceStatus.Present || s == AttendanceStatus.HalfDay;
    }

    public static boolean countsAsWorked(AttendanceStatus s) {
        return s == AttendanceStatus.Present || s == AttendanceStatus.WorkFromHome || s == AttendanceStatus.OnDuty;
    }

    public static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
