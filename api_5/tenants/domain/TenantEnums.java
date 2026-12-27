package com.hrm.api.tenants.domain;

public final class TenantEnums {

    private TenantEnums() {}

    /** Who is notified when an employee exceeds the monthly late-arrival limit (SRS 5.4). */
    public enum LateEscalation { None, NotifyManager, NotifyManagerAndHr }
}
