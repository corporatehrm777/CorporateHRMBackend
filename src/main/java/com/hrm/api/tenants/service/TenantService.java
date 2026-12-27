package com.hrm.api.tenants.service;

import com.hrm.api.platform.service.PlatformSettingsService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.NewUserAccount;
import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.DomainException;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.RoleNames;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.tenancy.TenantScopeRunner;
import com.hrm.api.tenants.domain.CompanySetting;
import com.hrm.api.tenants.domain.Tenant;
import com.hrm.api.tenants.domain.TenantConfigurationHistory;
import com.hrm.api.tenants.dto.TenantDtos.CompanySettingDto;
import com.hrm.api.tenants.dto.TenantDtos.CreateTenantRequest;
import com.hrm.api.tenants.dto.TenantDtos.PlatformUsageSummaryDto;
import com.hrm.api.tenants.dto.TenantDtos.TenantConfigurationHistoryDto;
import com.hrm.api.tenants.dto.TenantDtos.TenantDto;
import com.hrm.api.tenants.dto.TenantDtos.UpdateCompanySettingRequest;
import com.hrm.api.tenants.dto.TenantDtos.UpdateTenantRequest;
import com.hrm.api.tenants.event.TenantCreatedEvent;
import com.hrm.api.tenants.repository.CompanySettingRepository;
import com.hrm.api.tenants.repository.TenantConfigurationHistoryRepository;
import com.hrm.api.tenants.repository.TenantRepository;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tenant lifecycle (platform console) and company settings (tenant console). */
@Service
public class TenantService {

    private static final Logger log = LoggerFactory.getLogger(TenantService.class);
    private final TenantRepository tenantRepository;
    private final CompanySettingRepository settingRepository;
    private final TenantConfigurationHistoryRepository historyRepository;
    private final List<TenantUsageProvider> usageProviders;
    private final UserAccountService userAccountService;
    private final TenantScopeRunner tenantScope;
    private final ApplicationEventPublisher events;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final PlatformSettingsService platformSettings;
    private final Clock clock;
    private final CompanySettingDefaults settingDefaults;
    private final int historyListLimit;

    public TenantService(
        TenantRepository tenantRepository,
        CompanySettingRepository settingRepository,
        TenantConfigurationHistoryRepository historyRepository,
        List<TenantUsageProvider> usageProviders,
        UserAccountService userAccountService,
        TenantScopeRunner tenantScope,
        ApplicationEventPublisher events,
        AuditService auditService,
        ObjectMapper objectMapper,
        PlatformSettingsService platformSettings,
        Clock clock,
        CompanySettingDefaults settingDefaults,
        HrmProperties properties
    ) {
        this.tenantRepository = tenantRepository;
        this.settingRepository = settingRepository;
        this.historyRepository = historyRepository;
        this.usageProviders = usageProviders;
        this.userAccountService = userAccountService;
        this.tenantScope = tenantScope;
        this.events = events;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.platformSettings = platformSettings;
        this.clock = clock;
        this.settingDefaults = settingDefaults;
        this.historyListLimit = properties.limits().historyListLimit();
    }

    // ---- Platform console --------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<TenantDto> getAll() {
        List<Tenant> tenants = tenantRepository.findAllByOrderByCompanyNameAsc();
        Map<String, Map<UUID, Long>> usage = collectUsage(tenants.stream().map(Tenant::getId).toList());
        return tenants.stream().map(t -> toDto(t, usage)).toList();
    }

    @Transactional(readOnly = true)
    public PlatformUsageSummaryDto getUsageSummary() {
        List<Tenant> tenants = tenantRepository.findAllByOrderByCompanyNameAsc();
        List<UUID> ids = tenants.stream().map(Tenant::getId).toList();
        Map<String, Map<UUID, Long>> usage = collectUsage(ids);
        List<TenantDto> dtos = tenants.stream().map(t -> toDto(t, usage)).toList();
        long users = userAccountService.countUsersByTenant(ids).values().stream().mapToLong(Long::longValue).sum();
        return new PlatformUsageSummaryDto(
            dtos.size(),
            (int) dtos.stream().filter(TenantDto::isActive).count(),
            total(usage, TenantUsageProvider.ACTIVE_EMPLOYEES),
            users,
            total(usage, TenantUsageProvider.BIOMETRIC_SYNC_FAILURES_24H),
            dtos);
    }

    @Transactional(readOnly = true)
    public Result<TenantDto> getCurrent() {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            return Result.failure(DomainError.notFound("TEN-001", "No active tenant context."));
        }
        return tenantRepository.findById(tenantId)
            .map(t -> Result.success(toDto(t, collectUsage(List.of(t.getId())))))
            .orElseGet(() -> Result.failure(DomainError.notFound("TEN-002", "Tenant not found.")));
    }

    @Transactional
    public Result<TenantDto> createTenant(CreateTenantRequest req) {
        String code = req.tenantCode().trim().toUpperCase(Locale.ROOT);
        if (tenantRepository.existsByTenantCode(code)) {
            return Result.failure(DomainError.conflict("TEN-003", "Tenant code '" + code + "' already exists."));
        }
        Result<String> zone = validZone(req.timeZoneId(), platformSettings.current().defaultTimeZoneId());
        if (zone.isFailure()) {
            return zone.propagateFailure();
        }
        boolean wantsAdmin = notBlank(req.adminEmail()) && notBlank(req.adminInitialPassword());
        if (wantsAdmin && userAccountService.emailExists(req.adminEmail())) {
            return Result.failure(DomainError.conflict("TEN-006", "Admin email '" + req.adminEmail().trim() + "' is already registered."));
        }

        Tenant tenant = new Tenant();
        tenant.setTenantCode(code);
        tenant.setCompanyName(req.companyName().trim());
        tenant.setLegalName(notBlank(req.legalName()) ? req.legalName().trim() : req.companyName().trim());
        tenant.setRegistrationNumber(trimOrEmpty(req.registrationNumber()));
        tenant.setPrimaryEmail(req.primaryEmail().trim());
        tenant.setPhone(trimOrEmpty(req.phone()));
        tenant.setAddress(trimOrEmpty(req.address()));
        tenant.setTimeZoneId(zone.getValue());
        tenant.setActive(true);
        tenantRepository.save(tenant);

        // Provision tenant-owned defaults inside the new tenant's scope.
        Result<Void> provisioned = tenantScope.asTenant(tenant.getId(), () -> {
            settingRepository.save(settingDefaults.newSettings(tenant.getId(), tenant.getTimeZoneId()));
            events.publishEvent(new TenantCreatedEvent(tenant.getId(), code, tenant.getCompanyName(),
                platformSettings.current().defaultCountry(), LocalDate.now(clock.withZone(ZoneId.of(tenant.getTimeZoneId())))));
            if (!wantsAdmin) {
                return Result.ok();
            }
            UUID companyAdminRole = userAccountService.systemRoleId(RoleNames.COMPANY_ADMIN).orElse(null);
            return userAccountService.createAccount(new NewUserAccount(
                tenant.getId(), null, req.adminEmail(),
                notBlank(req.adminFullName()) ? req.adminFullName() : tenant.getCompanyName() + " Admin",
                req.adminInitialPassword(), companyAdminRole == null ? List.of() : List.of(companyAdminRole), true
            )).map(account -> (Void) null);
        });
        if (provisioned.isFailure()) {
            throw new DomainException(provisioned.getError()); // roll back the whole provisioning
        }

        TenantDto dto = toDto(tenant, Map.of());
        auditService.record(tenant.getId(), "Tenant", tenant.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<TenantDto> updateTenant(UUID id, UpdateTenantRequest req) {
        Tenant tenant = tenantRepository.findById(id).orElse(null);
        if (tenant == null) {
            return Result.failure(DomainError.notFound("TEN-004", "Tenant not found."));
        }
        Result<String> zone = validZone(req.timeZoneId(), tenant.getTimeZoneId());
        if (zone.isFailure()) {
            return zone.propagateFailure();
        }
        TenantDto before = toDto(tenant, Map.of());
        tenant.setCompanyName(req.companyName().trim());
        tenant.setLegalName(notBlank(req.legalName()) ? req.legalName().trim() : tenant.getLegalName());
        tenant.setRegistrationNumber(req.registrationNumber() != null ? req.registrationNumber().trim() : tenant.getRegistrationNumber());
        tenant.setPrimaryEmail(req.primaryEmail().trim());
        tenant.setPhone(trimOrEmpty(req.phone()));
        tenant.setAddress(trimOrEmpty(req.address()));
        tenant.setTimeZoneId(zone.getValue());
        TenantDto after = toDto(tenant, collectUsage(List.of(id)));
        auditService.record(id, "Tenant", id, "Update", before, after);
        return Result.success(after);
    }

    @Transactional
    public Result<TenantDto> setActivation(UUID id, boolean isActive) {
        Tenant tenant = tenantRepository.findById(id).orElse(null);
        if (tenant == null) {
            return Result.failure(DomainError.notFound("TEN-005", "Tenant not found."));
        }
        tenant.setActive(isActive);
        auditService.record(id, "Tenant", id, isActive ? "Activate" : "Deactivate", null, isActive);
        return Result.success(toDto(tenant, collectUsage(List.of(id))));
    }

    // ---- Tenant console: company settings ----------------------------------------------------

    @Transactional(readOnly = true)
    public CompanySettingDto getSettings() {
        return TenantQueryService.toSettingDto(loadSettings(TenantContext.requireTenantId()));
    }

    @Transactional
    public Result<CompanySettingDto> updateSettings(UpdateCompanySettingRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        CompanySetting s = loadSettings(tenantId);
        Result<String> zone = validZone(req.defaultTimeZoneId(), s.getDefaultTimeZoneId());
        if (zone.isFailure()) {
            return zone.propagateFailure();
        }
        String previousJson = toJson(TenantQueryService.toSettingDto(s));
        s.setDefaultTimeZoneId(zone.getValue());
        s.setMonthlyLateArrivalLimit(req.monthlyLateArrivalLimit());
        s.setLateEscalation(req.lateEscalation());
        s.setDuplicatePunchWindowSeconds(req.duplicatePunchWindowSeconds());
        s.setAttendanceAutoSyncIntervalMinutes(req.attendanceAutoSyncIntervalMinutes());
        s.setEnableEmailNotifications(req.enableEmailNotifications());
        s.setEnableBirthdayVisibility(req.enableBirthdayVisibility());
        s.setEnableWorkAnniversaryVisibility(req.enableWorkAnniversaryVisibility());
        s.setRequireHrApprovalForLeave(req.requireHrApprovalForLeave());
        s.setRequireHrApprovalForRegularization(req.requireHrApprovalForRegularization());
        s.setMaxOptionalHolidaysPerYear(req.maxOptionalHolidaysPerYear());
        settingRepository.save(s);

        CompanySettingDto updated = TenantQueryService.toSettingDto(s);
        TenantConfigurationHistory history = new TenantConfigurationHistory();
        history.setTenantId(tenantId);
        history.setSection("CompanySettings");
        history.setPreviousJson(previousJson);
        history.setNewJson(toJson(updated));
        history.setChangeReason(notBlank(req.changeReason()) ? req.changeReason().trim() : "Settings updated");
        historyRepository.save(history);
        auditService.record(tenantId, "CompanySetting", s.getId(), "Update", previousJson, history.getNewJson());
        return Result.success(updated);
    }

    @Transactional(readOnly = true)
    public List<TenantConfigurationHistoryDto> getConfigurationHistory() {
        return historyRepository.findByTenantIdOrderByCreatedAtUtcDesc(
            TenantContext.requireTenantId(), PageRequest.of(0, historyListLimit)).stream()
            .map(h -> new TenantConfigurationHistoryDto(h.getId(), h.getSection(), h.getPreviousJson(), h.getNewJson(),
                h.getChangeReason(), h.getCreatedAtUtc(), h.getCreatedByUserId()))
            .toList();
    }

    // ---- Helpers -----------------------------------------------------------------------------

    /** Usage counts are platform-wide, so providers run in system scope. */
    private Map<String, Map<UUID, Long>> collectUsage(List<UUID> tenantIds) {
        if (tenantIds.isEmpty()) {
            return Map.of();
        }
        return tenantScope.asSystem(() -> {
            Map<String, Map<UUID, Long>> usage = new HashMap<>();
            for (TenantUsageProvider provider : usageProviders) {
                usage.put(provider.metric(), provider.countByTenant(tenantIds));
            }
            return usage;
        });
    }

    private static long total(Map<String, Map<UUID, Long>> usage, String metric) {
        return usage.getOrDefault(metric, Map.of()).values().stream().mapToLong(Long::longValue).sum();
    }

    private static TenantDto toDto(Tenant t, Map<String, Map<UUID, Long>> usage) {
        return new TenantDto(
            t.getId(), t.getTenantCode(), t.getCompanyName(), t.getLegalName(), t.getRegistrationNumber(),
            t.getPrimaryEmail(), t.getPhone(), t.getAddress(), t.getTimeZoneId(), t.isActive(), t.getCreatedAtUtc(),
            usage.getOrDefault(TenantUsageProvider.ACTIVE_EMPLOYEES, Map.of()).getOrDefault(t.getId(), 0L),
            usage.getOrDefault(TenantUsageProvider.BRANCHES, Map.of()).getOrDefault(t.getId(), 0L));
    }

    private CompanySetting loadSettings(UUID tenantId) {
        return settingRepository.findByTenantId(tenantId).orElseGet(() -> settingRepository.save(
            settingDefaults.newSettings(tenantId, tenantRepository.findById(tenantId).map(Tenant::getTimeZoneId)
                .orElseGet(() -> platformSettings.current().defaultTimeZoneId()))));
    }

    private static Result<String> validZone(String requested, String fallback) {
        if (!notBlank(requested)) {
            return Result.success(fallback);
        }
        try {
            return Result.success(ZoneId.of(requested.trim()).getId());
        } catch (DateTimeException ex) {
            return Result.failure(DomainError.validation("TEN-007", "Unknown time zone '" + requested.trim() + "'."));
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException ex) {
            log.warn("Could not serialize tenant configuration history value of type {}", value.getClass().getName(), ex);
            return "{}";
        }
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String trimOrEmpty(String s) {
        return s == null ? "" : s.trim();
    }
}
