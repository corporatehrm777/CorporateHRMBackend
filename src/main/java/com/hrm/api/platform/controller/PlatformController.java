package com.hrm.api.platform.controller;

import com.hrm.api.platform.dto.PlatformDtos.PlatformSettingsDto;
import com.hrm.api.platform.dto.PlatformDtos.UpdatePlatformSettingsRequest;
import com.hrm.api.platform.service.PlatformSettingsService;
import com.hrm.api.shared.security.PermissionsCatalog.Platform;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/platform")
public class PlatformController {

    private final PlatformSettingsService settings;

    public PlatformController(PlatformSettingsService settings) {
        this.settings = settings;
    }

    @GetMapping("/settings")
    @RequiresPermission(Platform.MANAGE_SETTINGS)
    public PlatformSettingsDto getSettings() {
        return settings.get();
    }

    @PutMapping("/settings")
    @RequiresPermission(Platform.MANAGE_SETTINGS)
    public ResponseEntity<PlatformSettingsDto> updateSettings(@Valid @RequestBody UpdatePlatformSettingsRequest req) {
        return ResultResponseMapper.toResponse(settings.update(req));
    }
}
