package com.hrm.api.communications.dto;

import com.hrm.api.communications.domain.CommunicationEnums;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CommunicationDtos {

    private CommunicationDtos() {}

    public record AnnouncementTargetInput(
        @NotNull CommunicationEnums.AnnouncementTargetType targetType,
        UUID targetEntityId
    ) {}

    /** No targets means the whole company. */
    public record SaveAnnouncementRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 8000) String body,
        @NotNull CommunicationEnums.AnnouncementPriority priority,
        Instant expiresAtUtc,
        @Valid @Size(max = 200) List<AnnouncementTargetInput> targets
    ) {}

    public record AnnouncementTargetDto(CommunicationEnums.AnnouncementTargetType targetType, UUID targetEntityId, String targetName) {}

    public record AnnouncementDto(
        UUID id,
        String title,
        String body,
        CommunicationEnums.AnnouncementPriority priority,
        Instant publishedAtUtc,
        Instant expiresAtUtc,
        boolean isPublished,
        List<AnnouncementTargetDto> targets
    ) {}

    public record NotificationDto(
        UUID recipientId,
        UUID notificationId,
        String eventType,
        String title,
        String message,
        String referenceEntity,
        String referenceId,
        boolean isRead,
        Instant createdAtUtc
    ) {}

    public record NotificationInboxDto(List<NotificationDto> items, int page, int pageSize, long totalCount, long unreadCount) {}

    public record NotificationSettingDto(
        CommunicationEnums.NotificationEventType eventType,
        boolean inAppEnabled,
        boolean emailEnabled,
        boolean isDefault
    ) {}

    public record NotificationSettingInput(
        @NotNull CommunicationEnums.NotificationEventType eventType,
        boolean inAppEnabled,
        boolean emailEnabled
    ) {}

    public record UpdateNotificationSettingsRequest(@NotNull @Size(max = 50) List<@Valid NotificationSettingInput> settings) {}

    public record SaveCompanyEventRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @NotNull LocalDate eventDate,
        UUID branchId,
        @NotBlank @Size(max = 200) String location,
        @Size(max = 64) String category
    ) {}

    public record CompanyEventDto(
        UUID id,
        String title,
        String description,
        LocalDate eventDate,
        UUID branchId,
        String branchName,
        String location,
        String category
    ) {}

    public record CelebrationItemDto(
        UUID employeeId,
        String employeeCode,
        String fullName,
        String branchName,
        String departmentName,
        String celebrationType,
        LocalDate upcomingDate,
        Integer yearsOfService
    ) {}
}
