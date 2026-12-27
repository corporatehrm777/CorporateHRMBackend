package com.hrm.api.tenants.service;

import com.hrm.api.tenants.domain.CompanySetting;
import com.hrm.api.tenants.domain.Tenant;
import com.hrm.api.tenants.dto.TenantDtos.CompanySettingDto;
import com.hrm.api.tenants.dto.TenantDtos.TenantSummary;
import com.hrm.api.tenants.repository.CompanySettingRepository;
import com.hrm.api.tenants.repository.TenantRepository;
import com.hrm.api.shared.time.TenantTimeZoneProvider;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only public API of the tenants module (tenant directory, settings, time zone). */
@Service
public class TenantQueryService implements TenantTimeZoneProvider {

    private static final Logger log = LoggerFactory.getLogger(TenantQueryService.class);
    private final TenantRepository tenantRepository;
    private final CompanySettingRepository settingRepository;
    private final CompanySettingDefaults defaults;

    public TenantQueryService(TenantRepository tenantRepository, CompanySettingRepository settingRepository, CompanySettingDefaults defaults) {
        this.defaults = defaults;
        this.tenantRepository = tenantRepository;
        this.settingRepository = settingRepository;
    }

    @Transactional(readOnly = true)
    public Optional<TenantSummary> findSummary(UUID tenantId) {
        return tenantId == null ? Optional.empty() : tenantRepository.findById(tenantId).map(TenantQueryService::toSummary);
    }


    @Transactional(readOnly = true)
    public List<UUID> activeTenantIds() {
        return tenantRepository.findActiveIds();
    }

    @Transactional(readOnly = true)
    public CompanySettingDto settingsFor(UUID tenantId) {
        return toSettingDto(settingRepository.findByTenantId(tenantId)
            .orElseGet(() -> defaults.newSettings(tenantId, zoneFor(tenantId).getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public ZoneId zoneFor(UUID tenantId) {
        String zoneId = settingRepository.findByTenantId(tenantId).map(CompanySetting::getDefaultTimeZoneId)
            .or(() -> tenantRepository.findById(tenantId).map(Tenant::getTimeZoneId))
            .orElse(null);
        try {
            return zoneId == null || zoneId.isBlank() ? ZoneOffset.UTC : ZoneId.of(zoneId);
        } catch (DateTimeException ex) {
            log.warn("Tenant {} has invalid stored time zone '{}'; using UTC", tenantId, zoneId);
            return ZoneOffset.UTC;
        }
    }

    static TenantSummary toSummary(Tenant t) {
        return new TenantSummary(t.getId(), t.getTenantCode(), t.getCompanyName(), t.isActive());
    }

    static CompanySettingDto toSettingDto(CompanySetting s) {
        return new CompanySettingDto(
            s.getTenantId(), s.getDefaultTimeZoneId(), s.getMonthlyLateArrivalLimit(), s.getLateEscalation(),
            s.getDuplicatePunchWindowSeconds(), s.getAttendanceAutoSyncIntervalMinutes(), s.isEnableEmailNotifications(),
            s.isEnableBirthdayVisibility(), s.isEnableWorkAnniversaryVisibility(), s.isRequireHrApprovalForLeave(),
            s.isRequireHrApprovalForRegularization(), s.getMaxOptionalHolidaysPerYear());
    }
}
