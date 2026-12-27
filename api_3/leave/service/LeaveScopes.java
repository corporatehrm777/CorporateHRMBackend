package com.hrm.api.leave.service;

import com.hrm.api.shared.security.PermissionsCatalog;
import java.util.List;

/** Permission sets that define leave data visibility (everyone vs. direct team). */
final class LeaveScopes {

    static final List<String> ALL = List.of(
        PermissionsCatalog.Leave.APPROVE_HR, PermissionsCatalog.Leave.MANAGE_POLICIES, PermissionsCatalog.Employees.READ_ALL);
    static final List<String> TEAM = List.of(PermissionsCatalog.Leave.APPROVE_TEAM);

    private LeaveScopes() {}
}
