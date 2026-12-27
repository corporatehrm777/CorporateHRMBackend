package com.hrm.api.attendance.service;

import com.hrm.api.shared.security.PermissionsCatalog.Attendance;
import java.util.List;
import java.util.UUID;

/** Visibility permission groups and sentinel values shared by attendance services. */
final class AttendanceScopes {
    static final List<String> ALL = List.of(Attendance.READ_ALL);
    static final List<String> TEAM = List.of(Attendance.READ_TEAM);
    static final UUID NO_EMPLOYEE = new UUID(0L, 0L);
    private AttendanceScopes() {}
}
