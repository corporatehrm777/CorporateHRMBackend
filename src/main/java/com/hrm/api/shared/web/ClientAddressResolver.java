package com.hrm.api.shared.web;

import com.hrm.api.shared.config.HrmProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Resolves the originating client address for rate limiting. {@code X-Forwarded-For} is honoured only
 * when the direct peer is a configured trusted proxy ({@code hrm.security.trusted-proxies}, e.g. the
 * Next.js BFF on loopback); its right-most entry is the address that proxy observed. Any other peer is
 * the client itself, so a forged header from the internet changes nothing.
 */
@Component
public class ClientAddressResolver {

    public static final String FORWARDED_FOR = "X-Forwarded-For";

    private final List<Cidr> trustedProxies;

    public ClientAddressResolver(HrmProperties properties) {
        this.trustedProxies = properties.security().trustedProxiesOrEmpty().stream()
            .map(Cidr::parse).flatMap(Optional::stream).toList();
    }

    public String resolve(HttpServletRequest request) {
        String peer = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        if (!isTrusted(peer)) {
            return peer;
        }
        String forwarded = request.getHeader(FORWARDED_FOR);
        if (forwarded == null || forwarded.isBlank()) {
            return peer;
        }
        String[] hops = forwarded.split(",");
        String candidate = hops[hops.length - 1].trim();
        return candidate.isEmpty() ? peer : candidate;
    }

    private boolean isTrusted(String address) {
        return trustedProxies.stream().anyMatch(cidr -> cidr.contains(address));
    }

    /** An IP literal or CIDR block ({@code 127.0.0.1}, {@code ::1}, {@code 10.0.0.0/8}). */
    private record Cidr(byte[] network, int prefixBits) {

        static Optional<Cidr> parse(String raw) {
            String value = raw == null ? "" : raw.trim();
            if (value.isEmpty()) {
                return Optional.empty();
            }
            int slash = value.indexOf('/');
            byte[] address = literal(slash < 0 ? value : value.substring(0, slash));
            if (address == null) {
                return Optional.empty();
            }
            int bits = slash < 0 ? address.length * 8 : Integer.parseInt(value.substring(slash + 1));
            return Optional.of(new Cidr(address, Math.max(0, Math.min(bits, address.length * 8))));
        }

        boolean contains(String candidate) {
            byte[] address = literal(candidate);
            if (address == null || address.length != network.length) {
                return false;
            }
            int full = prefixBits / 8;
            int rest = prefixBits % 8;
            for (int i = 0; i < full; i++) {
                if (address[i] != network[i]) {
                    return false;
                }
            }
            if (rest == 0) {
                return true;
            }
            int mask = 0xFF << (8 - rest) & 0xFF;
            return (address[full] & mask) == (network[full] & mask);
        }

        /** Parses an IP literal without DNS lookups (host names are never trusted). */
        private static byte[] literal(String value) {
            boolean looksLikeIp = value.contains(":") || value.matches("\\d{1,3}(\\.\\d{1,3}){3}");
            if (!looksLikeIp) {
                return null;
            }
            try {
                return InetAddress.getByName(value).getAddress();
            } catch (UnknownHostException | SecurityException ex) {
                return null;
            }
        }
    }
}
