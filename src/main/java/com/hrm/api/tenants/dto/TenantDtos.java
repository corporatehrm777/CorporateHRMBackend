package com.hrm.api.tenants.dto;

import com.hrm.api.tenants.domain.TenantEnums;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TenantDtos {

    private TenantDtos() {}

    public record TenantDto(
        UUID id,
        String tenantCode,
        String companyName,
        String legalName,
        String registrationNumber,
        String primaryEmail,
        String phone,
        String address,
        String timeZoneId,
        boolean isActive,
        Instant createdAtUtc,
        long activeEmployeesCount,
        long branchesCount
    ) {}

    public record CreateTenantRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{2,32}", message = "must be 2-32 letters, digits, '-' or '_'") String tenantCode,
        @NotBlank @Size(max = 200) String companyName,
        @Size(max = 250) String legalName,
        @Size(max = 100) String registrationNumber,
        @NotBlank @Email @Size(max = 200) String primaryEmail,
        @Size(max = 32) String phone,
        @Size(max = 500) String address,
        @Size(max = 64) String timeZoneId,
        @Size(max = 200) String adminFullName,
        @Email @Size(max = 200) String adminEmail,
        @Size(max = 256) String adminInitialPassword
    ) {
        @Override
        public String toString() {
            return "CreateTenantRequest[tenantCode=" + tenantCode + ", adminEmail=" + adminEmail + "]";
        }
    }

    public record UpdateTenantRequest(
        @NotBlank @Size(max = 200) String companyName,
        @Size(max = 250) String legalName,
        @Size(max = 100) String registrationNumber,
        @NotBlank @Email @Size(max = 200) String primaryEmail,
        @Size(max = 32) String phone,
        @Size(max = 500) String address,
        @Size(max = 64) String timeZoneId
    ) {}

    public record CompanySettingDto(
        UUID tenantId,
        String defaultTimeZoneId,
        int monthlyLateArrivalLimit,
        TenantEnums.LateEscalation lateEscalation,
        int duplicatePunchWindowSeconds,
        int attendanceAutoSyncIntervalMinutes,
        boolean enableEmailNotifications,
        boolean enableBirthdayVisibility,
        boolean enableWorkAnniversaryVisibility,
        boolean requireHrApprovalForLeave,
        boolean requireHrApprovalForRegularization,
        int maxOptionalHolidaysPerYear
    ) {}

    public record UpdateCompanySettingRequest(
        @Size(max = 64) String defaultTimeZoneId,
        @Min(0) @Max(31) int monthlyLateArrivalLimit,
        @NotNull TenantEnums.LateEscalation lateEscalation,
        @Min(0) @Max(3600) int duplicatePunchWindowSeconds,
        @Min(5) @Max(1440) int attendanceAutoSyncIntervalMinutes,
        boolean enableEmailNotifications,
        boolean enableBirthdayVisibility,
        boolean enableWorkAnniversaryVisibility,
        boolean requireHrApprovalForLeave,
        boolean requireHrApprovalForRegularization,
        @Min(0) @Max(50) int maxOptionalHolidaysPerYear,
        @Size(max = 300) String changeReason
    ) {}

    public record TenantConfigurationHistoryDto(
        UUID id,
        String section,
        String previousJson,
        String newJson,
        String changeReason,
        Instant createdAtUtc,
        UUID createdByUserId
    ) {}

    /** Module API view of a tenant for other features. */
    public record TenantSummary(UUID id, String tenantCode, String companyName, boolean isActive) {}

    public record PlatformUsageSummaryDto(
        int totalTenants,
        int activeTenants,
        long totalEmployeesAcrossPlatform,
        long totalUsersAcrossPlatform,
        long biometricSyncFailuresLast24Hours,
        List<TenantDto> tenants
    ) {}
}
