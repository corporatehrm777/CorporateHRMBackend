package com.hrm.api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(@NotBlank @Size(max = 200) String email, @NotBlank @Size(max = 256) String password) {
        @Override
        public String toString() {
            return "LoginRequest[email=" + email + "]";
        }
    }

    public record RefreshTokenRequest(@Size(max = 512) String refreshToken) {
        @Override
        public String toString() {
            return "RefreshTokenRequest[***]";
        }
    }

    public record ChangePasswordRequest(@NotBlank @Size(max = 256) String currentPassword, @NotBlank @Size(max = 256) String newPassword) {
        @Override
        public String toString() {
            return "ChangePasswordRequest[***]";
        }
    }

    public record AuthUserDto(
        UUID userId,
        UUID tenantId,
        String tenantCode,
        String companyName,
        UUID employeeId,
        String email,
        String fullName,
        List<String> roles,
        List<String> permissions,
        boolean mustChangePassword
    ) {}

    public record AuthTokenResponse(
        String accessToken,
        String refreshToken,
        Instant accessTokenExpiresAtUtc,
        Instant refreshTokenExpiresAtUtc,
        AuthUserDto user
    ) {
        @Override
        public String toString() {
            return "AuthTokenResponse[user=" + (user == null ? null : user.userId()) + "]";
        }
    }

}
