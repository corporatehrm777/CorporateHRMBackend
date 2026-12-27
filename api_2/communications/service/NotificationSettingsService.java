package com.hrm.api.communications.service;

import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.domain.NotificationSetting;
import com.hrm.api.communications.dto.CommunicationDtos.NotificationSettingDto;
import com.hrm.api.communications.dto.CommunicationDtos.NotificationSettingInput;
import com.hrm.api.communications.dto.CommunicationDtos.UpdateNotificationSettingsRequest;
import com.hrm.api.communications.repository.NotificationSettingRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.tenants.service.TenantQueryService;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Per-event channel configuration (PND-012, SRS 5.8 "notify where configured"). Without a row an
 * event is shown in-app and emailed when the company enabled email notifications.
 */
@Service
public class NotificationSettingsService {

    /** Effective channels for one event. */
    public record Channels(boolean inApp, boolean email) {
        boolean any() {
            return inApp || email;
        }
    }

    private final NotificationSettingRepository repository;
    private final TenantQueryService tenants;
    private final AuditService auditService;

    public NotificationSettingsService(NotificationSettingRepository repository, TenantQueryService tenants, AuditService auditService) {
        this.repository = repository;
        this.tenants = tenants;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Channels channelsFor(UUID tenantId, NotificationEventType eventType) {
        boolean emailAllowed = tenants.settingsFor(tenantId).enableEmailNotifications();
        return repository.findByTenantIdAndEventType(tenantId, eventType)
            .map(s -> new Channels(s.isInAppEnabled(), emailAllowed && s.isEmailEnabled()))
            .orElse(new Channels(true, emailAllowed));
    }

    @Transactional(readOnly = true)
    public List<NotificationSettingDto> getSettings() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<NotificationEventType, NotificationSetting> saved = repository.findAllByTenantId(tenantId).stream()
            .collect(Collectors.toMap(NotificationSetting::getEventType, s -> s));
        return Arrays.stream(NotificationEventType.values())
            .map(type -> {
                NotificationSetting s = saved.get(type);
                return s == null
                    ? new NotificationSettingDto(type, true, true, true)
                    : new NotificationSettingDto(type, s.isInAppEnabled(), s.isEmailEnabled(), false);
            })
            .toList();
    }

    @Transactional
    public Result<List<NotificationSettingDto>> updateSettings(UpdateNotificationSettingsRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        List<NotificationSettingDto> before = getSettings();
        for (NotificationSettingInput input : req.settings()) {
            NotificationSetting s = repository.findByTenantIdAndEventType(tenantId, input.eventType()).orElseGet(() -> {
                NotificationSetting fresh = new NotificationSetting();
                fresh.setTenantId(tenantId);
                fresh.setEventType(input.eventType());
                return fresh;
            });
            s.setInAppEnabled(input.inAppEnabled());
            s.setEmailEnabled(input.emailEnabled());
            repository.save(s);
        }
        List<NotificationSettingDto> after = getSettings();
        auditService.record(tenantId, "NotificationSetting", tenantId, "Update", before, after);
        return Result.success(after);
    }
}
