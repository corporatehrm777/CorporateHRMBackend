package com.hrm.api.biometrics.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** A company's biometric integration (ATT-INT-001/002); credentials are AES-GCM encrypted (ATT-INT-004). */
@Entity
@Table(name = "biometric_api_configurations", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "name"}))
public class BiometricApiConfiguration extends TenantScopedEntity {

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_type", nullable = false, length = 32)
    private BiometricEnums.BiometricProviderType providerType;

    /** Vendor API base URL (pull providers); empty for push-only integrations. */
    @Column(name = "base_url", length = 500)
    private String baseUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_type", nullable = false, length = 32)
    private BiometricEnums.BiometricAuthType authType;

    @Column(name = "api_key_header_name", length = 100)
    private String apiKeyHeaderName;

    @Column(name = "encrypted_credentials", length = 4000)
    private String encryptedCredentials;

    /** Minutes between scheduled pulls; {@code null} uses the company default. */
    @Column(name = "sync_interval_minutes")
    private Integer syncIntervalMinutes;

    /** Time zone of vendor timestamps without an offset; {@code null} uses the company time zone. */
    @Column(name = "device_time_zone", length = 64)
    private String deviceTimeZone;

    /** JSON form of {@link PunchFieldMapping}. */
    @Column(name = "field_mapping_json", length = 4000)
    private String fieldMappingJson;

    @Column(name = "is_enabled", nullable = false)
    private boolean isEnabled = true;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BiometricEnums.BiometricProviderType getProviderType() { return providerType; }
    public void setProviderType(BiometricEnums.BiometricProviderType providerType) { this.providerType = providerType; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public BiometricEnums.BiometricAuthType getAuthType() { return authType; }
    public void setAuthType(BiometricEnums.BiometricAuthType authType) { this.authType = authType; }
    public String getApiKeyHeaderName() { return apiKeyHeaderName; }
    public void setApiKeyHeaderName(String apiKeyHeaderName) { this.apiKeyHeaderName = apiKeyHeaderName; }
    public String getEncryptedCredentials() { return encryptedCredentials; }
    public void setEncryptedCredentials(String encryptedCredentials) { this.encryptedCredentials = encryptedCredentials; }
    public Integer getSyncIntervalMinutes() { return syncIntervalMinutes; }
    public void setSyncIntervalMinutes(Integer syncIntervalMinutes) { this.syncIntervalMinutes = syncIntervalMinutes; }
    public String getDeviceTimeZone() { return deviceTimeZone; }
    public void setDeviceTimeZone(String deviceTimeZone) { this.deviceTimeZone = deviceTimeZone; }
    public String getFieldMappingJson() { return fieldMappingJson; }
    public void setFieldMappingJson(String fieldMappingJson) { this.fieldMappingJson = fieldMappingJson; }
    public boolean isEnabled() { return isEnabled; }
    public void setEnabled(boolean enabled) { isEnabled = enabled; }

    public boolean hasCredentials() {
        return encryptedCredentials != null && !encryptedCredentials.isEmpty();
    }
}
