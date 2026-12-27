package com.hrm.api.tenants.service;

import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.tenants.domain.CompanySetting;
import com.hrm.api.tenants.domain.TenantEnums;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Builds a tenant's initial company settings from {@code hrm.provisioning.company-settings}. */
@Component
public class CompanySettingDefaults {

    private final HrmProperties.Provisioning.CompanySettingsSeed seed;

    public CompanySettingDefaults(HrmProperties properties) {
        this.seed = properties.provisioning().companySettings();
        TenantEnums.LateEscalation.valueOf(seed.lateEscalation()); // fail fast on a typo
    }

    public CompanySetting newSettings(UUID tenantId, String timeZoneId) {
        CompanySetting s = new CompanySetting();
        s.setTenantId(tenantId);
        s.setDefaultTimeZoneId(timeZoneId);
        s.setMonthlyLateArrivalLimit(seed.monthlyLateArrivalLimit());
        s.setLateEscalation(TenantEnums.LateEscalation.valueOf(seed.lateEscalation()));
        s.setDuplicatePunchWindowSeconds(seed.duplicatePunchWindowSeconds());
        s.setAttendanceAutoSyncIntervalMinutes(seed.attendanceAutoSyncIntervalMinutes());
        s.setEnableEmailNotifications(seed.enableEmailNotifications());
        s.setEnableBirthdayVisibility(seed.enableBirthdayVisibility());
        s.setEnableWorkAnniversaryVisibility(seed.enableWorkAnniversaryVisibility());
        s.setRequireHrApprovalForLeave(seed.requireHrApprovalForLeave());
        s.setRequireHrApprovalForRegularization(seed.requireHrApprovalForRegularization());
        s.setMaxOptionalHolidaysPerYear(seed.maxOptionalHolidaysPerYear());
        return s;
    }
}
