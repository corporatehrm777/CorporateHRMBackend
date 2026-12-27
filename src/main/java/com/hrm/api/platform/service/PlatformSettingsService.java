package com.hrm.api.platform.service;

import com.hrm.api.platform.domain.PlatformSetting;
import com.hrm.api.platform.dto.PlatformDtos.PasswordRules;
import com.hrm.api.platform.dto.PlatformDtos.PlatformPolicy;
import com.hrm.api.platform.dto.PlatformDtos.PlatformSettingsDto;
import com.hrm.api.platform.dto.PlatformDtos.UpdatePlatformSettingsRequest;
import com.hrm.api.platform.repository.PlatformSettingRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public API of the platform module: live platform-wide policies. The row is created once at
 * startup from {@code hrm.security} / {@code hrm.provisioning}; afterwards the database is the
 * source of truth and the Super Admin changes it through the API.
 */
@Service
public class PlatformSettingsService {

    private final PlatformSettingRepository repository;
    private final HrmProperties properties;
    private final AuditService auditService;

    public PlatformSettingsService(PlatformSettingRepository repository, HrmProperties properties, AuditService auditService) {
        this.repository = repository;
        this.properties = properties;
        this.auditService = auditService;
    }

    /** Creates the settings row from configuration when it does not exist yet (startup bootstrap). */
    @Transactional
    public void initialize() {
        if (repository.findFirstByOrderByCreatedAtUtcAsc().isEmpty()) {
            repository.save(fromDefaults());
        }
    }

    @Transactional(readOnly = true)
    public PlatformPolicy current() {
        PlatformSetting s = repository.findFirstByOrderByCreatedAtUtcAsc().orElseGet(this::fromDefaults);
        return new PlatformPolicy(
            s.getDefaultTimeZoneId(),
            s.getDefaultCountry(),
            new PasswordRules(s.getPasswordMinLength(), s.getPasswordMaxLength(), s.isPasswordRequireUppercase(),
                s.isPasswordRequireLowercase(), s.isPasswordRequireDigit(), s.isPasswordRequireSpecial()),
            s.getMaxFailedLogins(),
            Duration.ofMinutes(s.getLockoutMinutes()));
    }

    @Transactional(readOnly = true)
    public PlatformSettingsDto get() {
        return toDto(repository.findFirstByOrderByCreatedAtUtcAsc().orElseGet(this::fromDefaults));
    }

    @Transactional
    public Result<PlatformSettingsDto> update(UpdatePlatformSettingsRequest req) {
        try {
            ZoneId.of(req.defaultTimeZoneId().trim());
        } catch (DateTimeException ex) {
            return Result.failure(DomainError.validation("PLT-001", "Unknown time zone '" + req.defaultTimeZoneId() + "'."));
        }
        if (req.passwordMinLength() > req.passwordMaxLength()) {
            return Result.failure(DomainError.validation("PLT-002", "Minimum password length cannot exceed the maximum."));
        }
        PlatformSetting s = repository.findFirstByOrderByCreatedAtUtcAsc().orElseGet(() -> repository.save(fromDefaults()));
        PlatformSettingsDto before = toDto(s);
        s.setDefaultTimeZoneId(req.defaultTimeZoneId().trim());
        s.setDefaultCountry(req.defaultCountry().trim());
        s.setPasswordMinLength(req.passwordMinLength());
        s.setPasswordMaxLength(req.passwordMaxLength());
        s.setPasswordRequireUppercase(req.passwordRequireUppercase());
        s.setPasswordRequireLowercase(req.passwordRequireLowercase());
        s.setPasswordRequireDigit(req.passwordRequireDigit());
        s.setPasswordRequireSpecial(req.passwordRequireSpecial());
        s.setMaxFailedLogins(req.maxFailedLogins());
        s.setLockoutMinutes(req.lockoutMinutes());
        repository.saveAndFlush(s);
        PlatformSettingsDto after = toDto(s);
        auditService.record(null, "PlatformSetting", s.getId(), "Update", before, after);
        return Result.success(after);
    }

    private PlatformSetting fromDefaults() {
        HrmProperties.Security security = properties.security();
        HrmProperties.Security.Password password = security.password();
        PlatformSetting s = new PlatformSetting();
        s.setDefaultTimeZoneId(properties.provisioning().defaultTimeZone());
        s.setDefaultCountry(properties.provisioning().defaultCountry());
        s.setPasswordMinLength(password.minLength());
        s.setPasswordMaxLength(password.maxLength());
        s.setPasswordRequireUppercase(password.requireUppercase());
        s.setPasswordRequireLowercase(password.requireLowercase());
        s.setPasswordRequireDigit(password.requireDigit());
        s.setPasswordRequireSpecial(password.requireSpecial());
        s.setMaxFailedLogins(security.maxFailedLogins());
        s.setLockoutMinutes((int) Math.max(1, security.lockoutDuration().toMinutes()));
        return s;
    }

    private static PlatformSettingsDto toDto(PlatformSetting s) {
        return new PlatformSettingsDto(s.getDefaultTimeZoneId(), s.getDefaultCountry(), s.getPasswordMinLength(),
            s.getPasswordMaxLength(), s.isPasswordRequireUppercase(), s.isPasswordRequireLowercase(),
            s.isPasswordRequireDigit(), s.isPasswordRequireSpecial(), s.getMaxFailedLogins(), s.getLockoutMinutes(),
            s.getUpdatedAtUtc());
    }
}
