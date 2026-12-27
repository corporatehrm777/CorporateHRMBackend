package com.hrm.api.biometrics.dto;

import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.biometrics.domain.BiometricEnums;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BiometricDtos {

    private BiometricDtos() {}

    /** Field mapping of a vendor payload; see {@code PunchFieldMapping}. */
    public record PunchFieldMappingDto(
        @Size(max = 200) String punchesPath,
        @Size(max = 64) String fromParam,
        @Size(max = 64) String toParam,
        @NotNull @Size(max = 200) String recordsPointer,
        @NotBlank @Size(max = 200) String employeeCodeField,
        @NotBlank @Size(max = 200) String timestampField,
        @NotNull BiometricEnums.TimestampFormat timestampFormat,
        @Size(max = 64) String timestampPattern,
        @NotBlank @Size(max = 200) String eventTypeField,
        @NotEmpty Map<String, AttendanceEnums.PunchEventType> eventTypeValues,
        @Size(max = 200) String deviceCodeField
    ) {}

    /** Provider catalogue with the documented default contract, used to pre-fill the UI. */
    public record BiometricProviderDto(
        BiometricEnums.BiometricProviderType providerType,
        boolean pullsFromVendor,
        boolean acceptsDevicePush,
        boolean available,
        PunchFieldMappingDto defaultMapping
    ) {}

    public record BiometricApiConfigDto(
        UUID id,
        String name,
        BiometricEnums.BiometricProviderType providerType,
        String baseUrl,
        BiometricEnums.BiometricAuthType authType,
        String apiKeyHeaderName,
        boolean hasCredentials,
        Integer syncIntervalMinutes,
        int effectiveSyncIntervalMinutes,
        String deviceTimeZone,
        PunchFieldMappingDto fieldMapping,
        boolean isEnabled
    ) {}

    /** {@code apiSecretPlaintext}: blank keeps the stored secret; set {@code clearSecret} to remove it. */
    public record SaveBiometricApiConfigRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull BiometricEnums.BiometricProviderType providerType,
        @Size(max = 500) String baseUrl,
        @NotNull BiometricEnums.BiometricAuthType authType,
        @Size(max = 100) String apiKeyHeaderName,
        @Size(max = 2000) String apiSecretPlaintext,
        boolean clearSecret,
        @Min(5) @Max(1440) Integer syncIntervalMinutes,
        @Size(max = 64) String deviceTimeZone,
        @Valid PunchFieldMappingDto fieldMapping,
        boolean isEnabled
    ) {
        @Override
        public String toString() {
            return "SaveBiometricApiConfigRequest[name=" + name + ", baseUrl=" + baseUrl + ", secret=***]";
        }
    }

    public record ConnectionTestResultDto(boolean reachable, int recordsReturned, long durationMillis, String message) {}

    public record BiometricMachineDto(
        UUID id,
        UUID branchId,
        String branchName,
        UUID apiConfigurationId,
        String apiConfigurationName,
        String deviceCode,
        String machineName,
        String serialNumber,
        String ipAddress,
        String locationLabel,
        boolean isActive,
        Instant lastSuccessfulSyncUtc,
        boolean pushEnabled,
        Instant pushSecretCreatedAtUtc,
        Instant pushLastUsedAtUtc
    ) {}

    public record SaveBiometricMachineRequest(
        @NotNull UUID branchId,
        @NotNull UUID apiConfigurationId,
        @NotBlank @Size(max = 64) String deviceCode,
        @NotBlank @Size(max = 150) String machineName,
        @Size(max = 100) String serialNumber,
        @Size(max = 64) String ipAddress,
        @Size(max = 150) String locationLabel,
        boolean isActive
    ) {}

    /**
     * Returned once when a device push secret is issued; the secret is never shown again.
     * The device signs {@code timestamp + "." + body} with HMAC-SHA256.
     */
    public record DevicePushCredentialDto(
        UUID machineId,
        String deviceCode,
        String pushPath,
        String secret,
        String timestampHeader,
        String signatureHeader,
        String signatureScheme,
        Instant createdAtUtc
    ) {
        @Override
        public String toString() {
            return "DevicePushCredentialDto[machineId=" + machineId + ", secret=***]";
        }
    }

    public record BiometricSyncLogDto(
        UUID id,
        UUID apiConfigurationId,
        UUID biometricMachineId,
        BiometricEnums.SyncTriggerMode triggerMode,
        Instant startedAtUtc,
        Instant completedAtUtc,
        BiometricEnums.SyncLogStatus status,
        int recordsRetrieved,
        int recordsInserted,
        int duplicatesSkipped,
        int unmappedCount,
        int rejectedCount,
        String errorMessage,
        int retryCount,
        UUID parentSyncLogId
    ) {}

    /** One punch in the standard contract (also the output of field mapping). */
    public record ExternalBiometricPunchPayload(
        String biometricEmployeeCode,
        Instant punchTimestampUtc,
        AttendanceEnums.PunchEventType eventType,
        String deviceCode
    ) {}

    public record TriggerBiometricSyncRequest(
        @NotNull UUID apiConfigurationId,
        UUID machineId,
        LocalDate fromDate,
        LocalDate toDate
    ) {}

    /** Manual import of a punch batch by an administrator (e.g. an exported device file). */
    public record ImportBiometricBatchRequest(
        @NotNull UUID machineId,
        @NotNull @Size(max = 5000) List<@Valid ExternalBiometricPunchPayload> punches
    ) {}
}
