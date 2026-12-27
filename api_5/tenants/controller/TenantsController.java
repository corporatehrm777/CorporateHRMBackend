package com.hrm.api.tenants.controller;

import com.hrm.api.shared.security.PermissionsCatalog.Organization;
import com.hrm.api.shared.security.PermissionsCatalog.Tenants;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import com.hrm.api.tenants.dto.TenantDtos.CompanySettingDto;
import com.hrm.api.tenants.dto.TenantDtos.CreateTenantRequest;
import com.hrm.api.tenants.dto.TenantDtos.PlatformUsageSummaryDto;
import com.hrm.api.tenants.dto.TenantDtos.TenantConfigurationHistoryDto;
import com.hrm.api.tenants.dto.TenantDtos.TenantDto;
import com.hrm.api.tenants.dto.TenantDtos.UpdateCompanySettingRequest;
import com.hrm.api.tenants.dto.TenantDtos.UpdateTenantRequest;
import com.hrm.api.tenants.service.TenantService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantsController {

    private final TenantService tenantService;

    public TenantsController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    @RequiresPermission(Tenants.MANAGE)
    public List<TenantDto> getAll() {
        return tenantService.getAll();
    }

    @GetMapping("/usage")
    @RequiresPermission(Tenants.VIEW_USAGE)
    public PlatformUsageSummaryDto getUsage() {
        return tenantService.getUsageSummary();
    }

    @GetMapping("/current")
    public ResponseEntity<TenantDto> getCurrent() {
        return ResultResponseMapper.toResponse(tenantService.getCurrent());
    }

    @PostMapping
    @RequiresPermission(Tenants.MANAGE)
    public ResponseEntity<TenantDto> createTenant(@Valid @RequestBody CreateTenantRequest req) {
        return ResultResponseMapper.toCreated(tenantService.createTenant(req), t -> "/api/v1/tenants/" + t.id());
    }

    @PutMapping("/{id}")
    @RequiresPermission(Tenants.MANAGE)
    public ResponseEntity<TenantDto> updateTenant(@PathVariable UUID id, @Valid @RequestBody UpdateTenantRequest req) {
        return ResultResponseMapper.toResponse(tenantService.updateTenant(id, req));
    }

    @PutMapping("/{id}/activation")
    @RequiresPermission(Tenants.MANAGE)
    public ResponseEntity<TenantDto> setActivation(@PathVariable UUID id, @RequestParam boolean isActive) {
        return ResultResponseMapper.toResponse(tenantService.setActivation(id, isActive));
    }

    @GetMapping("/settings")
    @RequiresPermission(Organization.READ)
    public CompanySettingDto getSettings() {
        return tenantService.getSettings();
    }

    @PutMapping("/settings")
    @RequiresPermission(Organization.MANAGE)
    public ResponseEntity<CompanySettingDto> updateSettings(@Valid @RequestBody UpdateCompanySettingRequest req) {
        return ResultResponseMapper.toResponse(tenantService.updateSettings(req));
    }

    @GetMapping("/history")
    @RequiresPermission(Organization.MANAGE)
    public List<TenantConfigurationHistoryDto> getHistory() {
        return tenantService.getConfigurationHistory();
    }
}
