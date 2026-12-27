package com.hrm.api.auth.service;

import com.hrm.api.accesscontrol.dto.AccessControlDtos.AccessGrant;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.LoginAccount;
import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.auth.domain.RefreshToken;
import com.hrm.api.auth.dto.AuthDtos.AuthTokenResponse;
import com.hrm.api.auth.dto.AuthDtos.AuthUserDto;
import com.hrm.api.auth.dto.AuthDtos.ChangePasswordRequest;
import com.hrm.api.auth.dto.AuthDtos.LoginRequest;
import com.hrm.api.auth.repository.RefreshTokenRepository;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.JwtService;
import com.hrm.api.tenants.dto.TenantDtos.TenantSummary;
import com.hrm.api.tenants.service.TenantQueryService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication use cases: password login with lockout, refresh-token rotation with replay
 * detection (a reused rotated token revokes every session of that user), logout and password change.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final DomainError INVALID_CREDENTIALS =
        DomainError.unauthorized("Auth.InvalidCredentials", "Invalid email or password.");

    private final UserAccountService accounts;
    private final TenantQueryService tenants;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String timingEqualizerHash;

    public AuthService(
        UserAccountService accounts,
        TenantQueryService tenants,
        RefreshTokenRepository refreshTokenRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        Clock clock
    ) {
        this.accounts = accounts;
        this.tenants = tenants;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.timingEqualizerHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Result<AuthTokenResponse> login(LoginRequest request) {
        Optional<LoginAccount> found = accounts.findLoginAccount(request.email());
        if (found.isEmpty()) {
            passwordEncoder.matches(request.password(), timingEqualizerHash); // same cost as a real check
            return Result.failure(INVALID_CREDENTIALS);
        }
        LoginAccount account = found.get();
        if (!account.canSignIn()) {
            passwordEncoder.matches(request.password(), timingEqualizerHash);
            // Do not reveal whether an address exists or is locked/disabled.
            return Result.failure(INVALID_CREDENTIALS);
        }
        if (!passwordEncoder.matches(request.password(), account.passwordHash())) {
            accounts.recordLoginOutcome(account.userId(), false);
            return Result.failure(INVALID_CREDENTIALS);
        }
        Result<TenantSummary> tenant = activeTenantOf(account);
        if (tenant.isFailure()) {
            return tenant.propagateFailure();
        }
        accounts.recordLoginOutcome(account.userId(), true);
        return Result.success(issueTokens(account, tenant.getValue()));
    }

    @Transactional
    public Result<AuthTokenResponse> refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return Result.failure(DomainError.validation("Auth.InvalidRefreshToken", "Refresh token is required."));
        }
        Instant now = clock.instant();
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash(rawRefreshToken)).orElse(null);
        if (existing == null) {
            return Result.failure(expired());
        }
        if (existing.isReplayOfRotatedToken()) {
            int revoked = revokeAllSessions(existing.getUserId(), now);
            log.warn("Refresh token replay detected for user {}; revoked {} active sessions", existing.getUserId(), revoked);
            return Result.failure(expired());
        }
        if (!existing.isActive(now)) {
            return Result.failure(expired());
        }
        LoginAccount account = accounts.findLoginAccount(existing.getUserId()).orElse(null);
        if (account == null || !account.canSignIn()) {
            existing.revoke(now);
            return Result.failure(DomainError.forbidden("Auth.AccountDisabled", "User account is inactive."));
        }
        Result<TenantSummary> tenant = activeTenantOf(account);
        if (tenant.isFailure()) {
            return tenant.propagateFailure();
        }
        AuthTokenResponse response = issueTokens(account, tenant.getValue());
        existing.rotate(now, hash(response.refreshToken()));
        return Result.success(response);
    }

    @Transactional
    public Result<Void> logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(hash(rawRefreshToken)).ifPresent(t -> t.revoke(clock.instant()));
        }
        return Result.ok();
    }

    @Transactional(readOnly = true)
    public Result<AuthUserDto> getMe() {
        UUID userId = CurrentUser.getUserIdOrNull();
        LoginAccount account = userId == null ? null : accounts.findLoginAccount(userId).orElse(null);
        if (account == null) {
            return Result.failure(DomainError.unauthorized("Auth.Unauthenticated", "User is not authenticated."));
        }
        TenantSummary tenant = tenants.findSummary(account.tenantId()).orElse(null);
        return Result.success(toUserDto(account, tenant, accounts.rolesAndPermissions(account.userId())));
    }

    @Transactional
    public Result<Void> changePassword(ChangePasswordRequest request) {
        UUID userId = CurrentUser.getUserIdOrNull();
        if (userId == null) {
            return Result.failure(DomainError.unauthorized("Auth.Unauthenticated", "User is not authenticated."));
        }
        Result<Void> changed = accounts.changePassword(userId, request.currentPassword(), request.newPassword());
        if (changed.isSuccess()) {
            revokeAllSessions(userId, clock.instant()); // sign out other devices
        }
        return changed;
    }

    private Result<TenantSummary> activeTenantOf(LoginAccount account) {
        if (account.tenantId() == null) {
            return Result.success(null); // platform account
        }
        TenantSummary tenant = tenants.findSummary(account.tenantId()).orElse(null);
        if (tenant == null || !tenant.isActive()) {
            return Result.failure(DomainError.forbidden("Auth.TenantInactive", "The organization account is inactive or suspended."));
        }
        return Result.success(tenant);
    }

    private AuthTokenResponse issueTokens(LoginAccount account, TenantSummary tenant) {
        AccessGrant grant = accounts.rolesAndPermissions(account.userId());
        JwtService.IssuedToken access = jwtService.issueAccessToken(account.userId(), account.tenantId(), account.employeeId(),
            account.email(), account.fullName(), grant.roles(), grant.permissions());

        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        String rawRefresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = clock.instant();
        Instant refreshExpiresAt = now.plus(jwtService.refreshTokenLifetime());
        refreshTokenRepository.save(RefreshToken.issue(account.userId(), account.tenantId(), hash(rawRefresh),
            now, refreshExpiresAt));
        return new AuthTokenResponse(access.token(), rawRefresh, access.expiresAtUtc(), refreshExpiresAt,
            toUserDto(account, tenant, grant));
    }

    /** An administrator reset the password: every session of the user ends. */
    @org.springframework.context.event.EventListener
    @Transactional
    public void onPasswordResetByAdmin(com.hrm.api.accesscontrol.event.PasswordResetByAdminEvent event) {
        revokeAllSessions(event.userId(), clock.instant());
    }

    private int revokeAllSessions(UUID userId, Instant now) {
        var active = refreshTokenRepository.findAllByUserIdAndRevokedAtUtcIsNull(userId);
        active.forEach(t -> t.revoke(now));
        return active.size();
    }

    private static AuthUserDto toUserDto(LoginAccount account, TenantSummary tenant, AccessGrant grant) {
        return new AuthUserDto(account.userId(), account.tenantId(),
            tenant != null ? tenant.tenantCode() : null, tenant != null ? tenant.companyName() : null,
            account.employeeId(), account.email(), account.fullName(), grant.roles(), grant.permissions(),
            account.mustChangePassword());
    }

    private static DomainError expired() {
        return DomainError.unauthorized("Auth.RefreshTokenInvalid", "Refresh token is expired or revoked.");
    }

    private static String hash(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable for refresh-token hashing.", ex);
        }
    }
}
