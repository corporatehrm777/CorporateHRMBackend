package com.hrm.api.biometrics.controller;

import com.hrm.api.biometrics.dto.BiometricDtos.BiometricSyncLogDto;
import com.hrm.api.biometrics.service.BiometricSyncService;
import com.hrm.api.biometrics.service.DeviceSignatureVerifier;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.DomainException;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Device push endpoint (ATT-INT-005, webhook). It has no user session: each request is
 * authenticated by the device's own HMAC signature over the raw body (see {@link DeviceSignatureVerifier}).
 */
@RestController
@RequestMapping("/api/v1/biometrics/devices")
public class DevicePushController {

    private final BiometricSyncService syncService;

    public DevicePushController(BiometricSyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping(value = "/{machineId}/punches", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BiometricSyncLogDto> receivePunches(
        @PathVariable UUID machineId,
        @RequestHeader(value = DeviceSignatureVerifier.TIMESTAMP_HEADER, required = false) String timestamp,
        @RequestHeader(value = DeviceSignatureVerifier.SIGNATURE_HEADER, required = false) String signature,
        @RequestBody byte[] body
    ) {
        BiometricSyncService.PushOutcome outcome = syncService.receiveDevicePush(machineId, timestamp, signature, body);
        if (!outcome.authenticated()) {
            throw new DomainException(DomainError.unauthorized("BIO-014", "Device signature missing, invalid or expired."));
        }
        if (outcome.log() == null) {
            throw new DomainException(DomainError.validation("BIO-015", outcome.error()));
        }
        return ResponseEntity.accepted().body(outcome.log());
    }
}
