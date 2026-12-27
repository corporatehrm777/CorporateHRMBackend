package com.hrm.api.communications.controller;

import com.hrm.api.communications.dto.CommunicationDtos.AnnouncementDto;
import com.hrm.api.communications.dto.CommunicationDtos.CelebrationItemDto;
import com.hrm.api.communications.dto.CommunicationDtos.CompanyEventDto;
import com.hrm.api.communications.dto.CommunicationDtos.NotificationInboxDto;
import com.hrm.api.communications.dto.CommunicationDtos.NotificationSettingDto;
import com.hrm.api.communications.dto.CommunicationDtos.SaveAnnouncementRequest;
import com.hrm.api.communications.dto.CommunicationDtos.SaveCompanyEventRequest;
import com.hrm.api.communications.dto.CommunicationDtos.UpdateNotificationSettingsRequest;
import com.hrm.api.communications.service.CommunicationService;
import com.hrm.api.communications.service.NotificationSettingsService;
import com.hrm.api.shared.security.PermissionsCatalog.Communications;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/communications")
public class CommunicationsController {

    private final CommunicationService communicationService;
    private final NotificationSettingsService notificationSettings;

    public CommunicationsController(CommunicationService communicationService, NotificationSettingsService notificationSettings) {
        this.communicationService = communicationService;
        this.notificationSettings = notificationSettings;
    }

    @GetMapping("/announcements")
    @RequiresPermission(Communications.READ)
    public List<AnnouncementDto> getAnnouncements(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return communicationService.getAnnouncements(includeInactive);
    }

    @PostMapping("/announcements")
    @RequiresPermission(Communications.MANAGE)
    public ResponseEntity<AnnouncementDto> publishAnnouncement(@Valid @RequestBody SaveAnnouncementRequest req) {
        return ResultResponseMapper.toCreated(communicationService.publishAnnouncement(req),
            a -> "/api/v1/communications/announcements/" + a.id());
    }

    @PutMapping("/announcements/{id}")
    @RequiresPermission(Communications.MANAGE)
    public ResponseEntity<AnnouncementDto> updateAnnouncement(@PathVariable UUID id, @Valid @RequestBody SaveAnnouncementRequest req) {
        return ResultResponseMapper.toResponse(communicationService.updateAnnouncement(id, req));
    }

    @PutMapping("/announcements/{id}/publication")
    @RequiresPermission(Communications.MANAGE)
    public ResponseEntity<AnnouncementDto> setPublication(@PathVariable UUID id, @RequestParam boolean published) {
        return ResultResponseMapper.toResponse(communicationService.setPublication(id, published));
    }

    @GetMapping("/notifications")
    @RequiresPermission(Communications.READ)
    public NotificationInboxDto getNotifications(@RequestParam(defaultValue = "1") int page, @RequestParam(required = false) Integer pageSize) {
        return communicationService.getMyNotifications(page, pageSize);
    }

    @PostMapping("/notifications/{recipientId}/read")
    @RequiresPermission(Communications.READ)
    public ResponseEntity<Void> markRead(@PathVariable UUID recipientId) {
        return ResultResponseMapper.toResponse(communicationService.markNotificationRead(recipientId));
    }

    @PostMapping("/notifications/read-all")
    @RequiresPermission(Communications.READ)
    public ResponseEntity<Void> markAllRead() {
        return ResultResponseMapper.toResponse(communicationService.markAllNotificationsRead());
    }

    @GetMapping("/notification-settings")
    @RequiresPermission(Communications.MANAGE)
    public List<NotificationSettingDto> getNotificationSettings() {
        return notificationSettings.getSettings();
    }

    @PutMapping("/notification-settings")
    @RequiresPermission(Communications.MANAGE)
    public ResponseEntity<List<NotificationSettingDto>> updateNotificationSettings(@Valid @RequestBody UpdateNotificationSettingsRequest req) {
        return ResultResponseMapper.toResponse(notificationSettings.updateSettings(req));
    }

    @GetMapping("/events")
    @RequiresPermission(Communications.READ)
    public List<CompanyEventDto> getEvents() {
        return communicationService.getEvents();
    }

    @PostMapping("/events")
    @RequiresPermission(Communications.MANAGE)
    public ResponseEntity<CompanyEventDto> createEvent(@Valid @RequestBody SaveCompanyEventRequest req) {
        return ResultResponseMapper.toCreated(communicationService.createEvent(req), e -> "/api/v1/communications/events/" + e.id());
    }

    @PutMapping("/events/{id}")
    @RequiresPermission(Communications.MANAGE)
    public ResponseEntity<CompanyEventDto> updateEvent(@PathVariable UUID id, @Valid @RequestBody SaveCompanyEventRequest req) {
        return ResultResponseMapper.toResponse(communicationService.updateEvent(id, req));
    }

    @DeleteMapping("/events/{id}")
    @RequiresPermission(Communications.MANAGE)
    public ResponseEntity<Void> deleteEvent(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(communicationService.deleteEvent(id));
    }

    @GetMapping("/celebrations")
    @RequiresPermission(Communications.READ)
    public List<CelebrationItemDto> getCelebrations(
        @RequestParam(required = false) Integer daysAhead,
        @RequestParam(required = false) UUID branchId,
        @RequestParam(required = false) UUID departmentId
    ) {
        return communicationService.getCelebrations(daysAhead, branchId, departmentId);
    }
}
