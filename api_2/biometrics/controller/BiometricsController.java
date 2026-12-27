package com.hrm.api.biometrics.controller;

import com.hrm.api.attendance.dto.AttendanceDtos.RemapOutcome;
import com.hrm.api.attendance.dto.AttendanceDtos.UnmappedCodeSummary;
import com.hrm.api.attendance.service.PunchService;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricApiConfigDto;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricMachineDto;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricProviderDto;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricSyncLogDto;
import com.hrm.api.biometrics.dto.BiometricDtos.ConnectionTestResultDto;
import com.hrm.api.biometrics.dto.BiometricDtos.DevicePushCredentialDto;
import com.hrm.api.biometrics.dto.BiometricDtos.ImportBiometricBatchRequest;
import com.hrm.api.biometrics.dto.BiometricDtos.SaveBiometricApiConfigRequest;
import com.hrm.api.biometrics.dto.BiometricDtos.SaveBiometricMachineRequest;
import com.hrm.api.biometrics.dto.BiometricDtos.TriggerBiometricSyncRequest;
import com.hrm.api.biometrics.service.BiometricConfigService;
import com.hrm.api.biometrics.service.BiometricSyncService;
import com.hrm.api.shared.security.PermissionsCatalog.Biometrics;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.tenancy.TenantContext;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/biometrics")
public class BiometricsController {

    private final BiometricConfigService configService;
    private final BiometricSyncService syncService;
    private final PunchService punches;

    public BiometricsController(BiometricConfigService configService, BiometricSyncService syncService, PunchService punches) {
        this.configService = configService;
        this.syncService = syncService;
        this.punches = punches;
    }

    @GetMapping("/providers")
    @RequiresPermission(Biometrics.READ)
    public List<BiometricProviderDto> getProviders() {
        return configService.getProviders();
    }

    @GetMapping("/configs")
    @RequiresPermission(Biometrics.READ)
    public List<BiometricApiConfigDto> getConfigs() {
        return configService.getConfigs();
    }

    @PostMapping("/configs")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<BiometricApiConfigDto> createConfig(@Valid @RequestBody SaveBiometricApiConfigRequest req) {
        return ResultResponseMapper.toCreated(configService.createConfig(req), c -> "/api/v1/biometrics/configs/" + c.id());
    }

    @PutMapping("/configs/{id}")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<BiometricApiConfigDto> updateConfig(@PathVariable UUID id, @Valid @RequestBody SaveBiometricApiConfigRequest req) {
        return ResultResponseMapper.toResponse(configService.updateConfig(id, req));
    }

    @PostMapping("/configs/{id}/test")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<ConnectionTestResultDto> testConnection(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(configService.testConnection(id));
    }

    @GetMapping("/machines")
    @RequiresPermission(Biometrics.READ)
    public List<BiometricMachineDto> getMachines() {
        return configService.getMachines();
    }

    @PostMapping("/machines")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<BiometricMachineDto> createMachine(@Valid @RequestBody SaveBiometricMachineRequest req) {
        return ResultResponseMapper.toCreated(configService.createMachine(req), m -> "/api/v1/biometrics/machines/" + m.id());
    }

    @PutMapping("/machines/{id}")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<BiometricMachineDto> updateMachine(@PathVariable UUID id, @Valid @RequestBody SaveBiometricMachineRequest req) {
        return ResultResponseMapper.toResponse(configService.updateMachine(id, req));
    }

    /** Issues or rotates the device push secret; the plaintext appears only in this response. */
    @PostMapping("/machines/{id}/push-secret")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<DevicePushCredentialDto> issuePushSecret(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(configService.issuePushSecret(id));
    }

    @DeleteMapping("/machines/{id}/push-secret")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<BiometricMachineDto> revokePushSecret(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(configService.revokePushSecret(id));
    }

    @GetMapping("/sync-logs")
    @RequiresPermission(Biometrics.READ)
    public List<BiometricSyncLogDto> getSyncLogs() {
        return syncService.getSyncLogs();
    }

    @PostMapping("/sync")
    @RequiresPermission(Biometrics.TRIGGER_SYNC)
    public ResponseEntity<BiometricSyncLogDto> triggerSync(@Valid @RequestBody TriggerBiometricSyncRequest req) {
        return ResultResponseMapper.toResponse(syncService.triggerSync(req));
    }

    @PostMapping("/sync-logs/{id}/retry")
    @RequiresPermission(Biometrics.TRIGGER_SYNC)
    public ResponseEntity<BiometricSyncLogDto> retrySync(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(syncService.retrySync(id));
    }

    /** Administrator import of a punch batch for one machine (e.g. an exported device file). */
    @PostMapping("/import")
    @RequiresPermission(Biometrics.MANAGE)
    public ResponseEntity<BiometricSyncLogDto> importBatch(@Valid @RequestBody ImportBiometricBatchRequest req) {
        return ResultResponseMapper.toResponse(syncService.importBatch(req));
    }

    @GetMapping("/unmapped-codes")
    @RequiresPermission(Biometrics.READ)
    public List<UnmappedCodeSummary> getUnmappedCodes() {
        return punches.unmappedCodes(TenantContext.requireTenantId());
    }

    /** Re-links unmapped punches after employee biometric codes were corrected. */
    @PostMapping("/unmapped-codes/remap")
    @RequiresPermission(Biometrics.MANAGE)
    public RemapOutcome remapUnmapped() {
        return punches.remapUnmapped(TenantContext.requireTenantId());
    }
}
