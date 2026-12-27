package com.hrm.api.biometrics.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "biometric_machines", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "device_code"}))
public class BiometricMachine extends TenantScopedEntity {

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "api_configuration_id", nullable = false)
    private UUID apiConfigurationId;

    @Column(name = "device_code", nullable = false, length = 64)
    private String deviceCode = "";

    @Column(name = "machine_name", nullable = false, length = 150)
    private String machineName = "";

    @Column(name = "serial_number", length = 100)
    private String serialNumber = "";

    @Column(name = "ip_address", length = 64)
    private String ipAddress = "";

    @Column(name = "location_label", length = 150)
    private String locationLabel = "";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "last_successful_sync_utc")
    private Instant lastSuccessfulSyncUtc;

    /** Per-device HMAC secret for signed pushes, AES-GCM encrypted; {@code null} disables pushes. */
    @Column(name = "webhook_secret_encrypted", length = 500)
    private String webhookSecretEncrypted;

    @Column(name = "webhook_secret_created_at_utc")
    private Instant webhookSecretCreatedAtUtc;

    @Column(name = "webhook_last_used_at_utc")
    private Instant webhookLastUsedAtUtc;

    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public UUID getApiConfigurationId() { return apiConfigurationId; }
    public void setApiConfigurationId(UUID apiConfigurationId) { this.apiConfigurationId = apiConfigurationId; }
    public String getDeviceCode() { return deviceCode; }
    public void setDeviceCode(String deviceCode) { this.deviceCode = deviceCode; }
    public String getMachineName() { return machineName; }
    public void setMachineName(String machineName) { this.machineName = machineName; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getLocationLabel() { return locationLabel; }
    public void setLocationLabel(String locationLabel) { this.locationLabel = locationLabel; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public Instant getLastSuccessfulSyncUtc() { return lastSuccessfulSyncUtc; }
    public void setLastSuccessfulSyncUtc(Instant lastSuccessfulSyncUtc) { this.lastSuccessfulSyncUtc = lastSuccessfulSyncUtc; }

    public String getWebhookSecretEncrypted() { return webhookSecretEncrypted; }
    public void setWebhookSecretEncrypted(String value) { this.webhookSecretEncrypted = value; }
    public Instant getWebhookSecretCreatedAtUtc() { return webhookSecretCreatedAtUtc; }
    public void setWebhookSecretCreatedAtUtc(Instant value) { this.webhookSecretCreatedAtUtc = value; }
    public Instant getWebhookLastUsedAtUtc() { return webhookLastUsedAtUtc; }
    public void setWebhookLastUsedAtUtc(Instant value) { this.webhookLastUsedAtUtc = value; }
}
