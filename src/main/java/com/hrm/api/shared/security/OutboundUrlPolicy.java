package com.hrm.api.shared.security;

import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * SSRF guard for tenant-configured integration endpoints. Only HTTPS to public addresses is allowed
 * (optionally restricted to an allowlist). Private, loopback, link-local (cloud metadata) and
 * multicast targets are rejected unless {@code hrm.biometrics.allow-insecure-targets} is set (dev only).
 * Checked both when the URL is saved and right before every outbound call.
 */
@Component
public class OutboundUrlPolicy {

    private final List<String> allowedHosts;
    private final boolean allowInsecureTargets;

    public OutboundUrlPolicy(HrmProperties properties) {
        this.allowedHosts = properties.biometrics().allowedHostsOrEmpty().stream()
            .map(h -> h.toLowerCase(Locale.ROOT).trim())
            .filter(h -> !h.isEmpty())
            .toList();
        this.allowInsecureTargets = properties.biometrics().allowInsecureTargets();
    }

    public Result<URI> check(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return invalid("Integration URL is required.");
        }
        final URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            return invalid("Integration URL is malformed.");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"https".equals(scheme) && !(allowInsecureTargets && "http".equals(scheme))) {
            return invalid("Integration URL must use HTTPS.");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank() || uri.getUserInfo() != null) {
            return invalid("Integration URL must contain a host and no embedded credentials.");
        }
        if (!allowedHosts.isEmpty() && allowedHosts.stream().noneMatch(rule -> hostMatches(host, rule))) {
            return invalid("Integration host '" + host + "' is not on the allowlist.");
        }
        if (!allowInsecureTargets) {
            try {
                for (InetAddress address : InetAddress.getAllByName(host)) {
                    if (isInternal(address)) {
                        return invalid("Integration host resolves to a private or reserved address.");
                    }
                }
            } catch (UnknownHostException ex) {
                return invalid("Integration host cannot be resolved.");
            }
        }
        return Result.success(uri);
    }

    private static boolean hostMatches(String host, String rule) {
        String h = host.toLowerCase(Locale.ROOT);
        return rule.startsWith("*.") ? h.endsWith(rule.substring(1)) : h.equals(rule);
    }

    private static boolean isInternal(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress()
            || a.isSiteLocalAddress() || a.isMulticastAddress()) {
            return true;
        }
        byte[] b = a.getAddress();
        boolean uniqueLocalV6 = b.length == 16 && (b[0] & 0xFE) == 0xFC;          // fc00::/7
        boolean carrierGradeNat = b.length == 4 && (b[0] & 0xFF) == 100 && (b[1] & 0xC0) == 64; // 100.64/10
        return uniqueLocalV6 || carrierGradeNat;
    }

    private static Result<URI> invalid(String message) {
        return Result.failure(DomainError.validation("Integration.UrlRejected", message));
    }
}
