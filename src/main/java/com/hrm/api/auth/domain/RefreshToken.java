package com.hrm.api.auth.domain;

import com.hrm.api.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Opaque refresh token; only its SHA-256 hash is stored. Rotation links each token to its successor. */
@Entity
@Table(name = "refresh_tokens", indexes = @Index(name = "ix_refresh_tokens_user_revoked", columnList = "user_id, revoked_at_utc"))
public class RefreshToken extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 200)
    private String tokenHash = "";

    @Column(name = "expires_at_utc", nullable = false)
    private Instant expiresAtUtc;

    @Column(name = "created_at_utc", nullable = false)
    private Instant createdAtUtc;

    @Column(name = "revoked_at_utc")
    private Instant revokedAtUtc;

    @Column(name = "replaced_by_token_hash", length = 200)
    private String replacedByTokenHash;

    public static RefreshToken issue(UUID userId, UUID tenantId, String tokenHash, Instant now, Instant expiresAt) {
        RefreshToken token = new RefreshToken();
        token.userId = userId;
        token.tenantId = tenantId;
        token.tokenHash = tokenHash;
        token.createdAtUtc = now;
        token.expiresAtUtc = expiresAt;
        return token;
    }

    public boolean isActive(Instant now) {
        return revokedAtUtc == null && now.isBefore(expiresAtUtc);
    }

    /** A revoked token that was rotated and is presented again signals theft (replay). */
    public boolean isReplayOfRotatedToken() {
        return revokedAtUtc != null && replacedByTokenHash != null;
    }

    public void rotate(Instant now, String successorHash) {
        revokedAtUtc = now;
        replacedByTokenHash = successorHash;
    }

    public void revoke(Instant now) {
        if (revokedAtUtc == null) {
            revokedAtUtc = now;
        }
    }

    public UUID getUserId() { return userId; }
    public UUID getTenantId() { return tenantId; }
    public String getTokenHash() { return tokenHash; }
    public Instant getExpiresAtUtc() { return expiresAtUtc; }
    public Instant getCreatedAtUtc() { return createdAtUtc; }
    public Instant getRevokedAtUtc() { return revokedAtUtc; }
    public String getReplacedByTokenHash() { return replacedByTokenHash; }
}
