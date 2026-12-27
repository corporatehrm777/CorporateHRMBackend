package com.hrm.api.platform.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;

public final class PlatformDtos {

    private PlatformDtos() {}

    /** Live platform policies, read by other modules through {@code PlatformSettingsService}. */
    public record PlatformPolicy(
        String defaultTimeZoneId,
        String defaultCountry,
        PasswordRules password,
        int maxFailedLogins,
        Duration lockoutDuration
    ) {}

    public record PasswordRules(
        int minLength,
        int maxLength,
        boolean requireUppercase,
        boolean requireLowercase,
        boolean requireDigit,
        boolean requireSpecial
    ) {}

    public record PlatformSettingsDto(
        String defaultTimeZoneId,
        String defaultCountry,
        int passwordMinLength,
        int passwordMaxLength,
        boolean passwordRequireUppercase,
        boolean passwordRequireLowercase,
        boolean passwordRequireDigit,
        boolean passwordRequireSpecial,
        int maxFailedLogins,
        int lockoutMinutes,
        Instant updatedAtUtc
    ) {}

    public record UpdatePlatformSettingsRequest(
        @NotBlank @Size(max = 64) String defaultTimeZoneId,
        @NotBlank @Size(max = 64) String defaultCountry,
        @Min(6) @Max(128) int passwordMinLength,
        @Min(8) @Max(256) int passwordMaxLength,
        boolean passwordRequireUppercase,
        boolean passwordRequireLowercase,
        boolean passwordRequireDigit,
        boolean passwordRequireSpecial,
        @Min(1) @Max(50) int maxFailedLogins,
        @Min(1) @Max(1440) int lockoutMinutes
    ) {}
}
