package com.hrm.api.shared.security;

import com.hrm.api.shared.config.HrmProperties;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Issues and verifies bounded HS256 signed JWS access tokens; encrypted/compressed JWTs are rejected. */
@Component
public class JwtService {

    private static final JWSAlgorithm ALGORITHM = JWSAlgorithm.HS256;

    private final HrmProperties.Jwt settings;
    private final byte[] signingKey;
    private final Clock clock;

    public JwtService(HrmProperties properties, Clock clock) {
        this.settings = properties.jwt();
        this.signingKey = settings.signingKey().getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public record IssuedToken(String token, Instant expiresAtUtc) {}

    public IssuedToken issueAccessToken(
        UUID userId,
        UUID tenantId,
        UUID employeeId,
        String email,
        String fullName,
        Collection<String> roles,
        Collection<String> permissions
    ) {
        Instant now = clock.instant();
        Instant expires = now.plus(Duration.ofMinutes(settings.accessTokenMinutes()));
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
            .issuer(settings.issuer())
            .audience(settings.audience())
            .subject(userId.toString())
            .claim("email", email)
            .claim("name", fullName)
            .claim("roles", List.copyOf(roles))
            .claim("permissions", List.copyOf(permissions))
            .issueTime(Date.from(now))
            .expirationTime(Date.from(expires));
        if (tenantId != null) claims.claim("tenant_id", tenantId.toString());
        if (employeeId != null) claims.claim("employee_id", employeeId.toString());

        SignedJWT token = new SignedJWT(new JWSHeader.Builder(ALGORITHM).type(com.nimbusds.jose.JOSEObjectType.JWT).build(), claims.build());
        try {
            token.sign(new MACSigner(signingKey));
            return new IssuedToken(token.serialize(), expires);
        } catch (JOSEException ex) {
            throw new IllegalStateException("Unable to sign access token.", ex);
        }
    }

    public CurrentUser.HrmPrincipal parseAccessToken(String compact) {
        if (compact == null || compact.length() > settings.maxTokenLength()) {
            throw new SecurityException("Invalid access token.");
        }
        try {
            SignedJWT token = SignedJWT.parse(compact);
            if (!ALGORITHM.equals(token.getHeader().getAlgorithm()) || !token.verify(new MACVerifier(signingKey))) {
                throw new SecurityException("Invalid access token.");
            }
            JWTClaimsSet claims = token.getJWTClaimsSet();
            Instant now = clock.instant();
            if (!settings.issuer().equals(claims.getIssuer())
                || claims.getAudience() == null || !claims.getAudience().contains(settings.audience())
                || claims.getExpirationTime() == null || !claims.getExpirationTime().toInstant().isAfter(now)
                || claims.getSubject() == null) {
                throw new SecurityException("Invalid access token.");
            }
            return new CurrentUser.HrmPrincipal(
                UUID.fromString(claims.getSubject()),
                parseOptionalUuid(claims.getStringClaim("tenant_id")),
                parseOptionalUuid(claims.getStringClaim("employee_id")),
                claims.getStringClaim("email"),
                claims.getStringClaim("name"),
                extractStringSet(claims.getClaim("roles")),
                extractStringSet(claims.getClaim("permissions"))
            );
        } catch (ParseException | JOSEException | IllegalArgumentException ex) {
            throw new SecurityException("Invalid access token.", ex);
        }
    }

    public Duration refreshTokenLifetime() {
        return Duration.ofDays(settings.refreshTokenDays());
    }

    private static UUID parseOptionalUuid(String value) {
        return value != null && !value.isBlank() ? UUID.fromString(value) : null;
    }

    private static Set<String> extractStringSet(Object raw) {
        Set<String> values = new HashSet<>();
        if (raw instanceof Collection<?> items) {
            for (Object item : items) if (item != null) values.add(item.toString());
        }
        return Set.copyOf(values);
    }
}
