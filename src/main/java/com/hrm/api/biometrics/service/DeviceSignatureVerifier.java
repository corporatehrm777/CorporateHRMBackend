package com.hrm.api.biometrics.service;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Verifies signed device pushes, using the common webhook-signature scheme: the device sends
 * {@code X-HRM-Timestamp: <unix seconds>} and {@code X-HRM-Signature: v1=<hex HMAC-SHA256(secret,
 * timestamp + "." + body)>}. The timestamp window limits replay; punches are de-duplicated anyway.
 */
@Component
public class DeviceSignatureVerifier {

    public static final String TIMESTAMP_HEADER = "X-HRM-Timestamp";
    public static final String SIGNATURE_HEADER = "X-HRM-Signature";
    public static final String SCHEME = "v1";
    private static final String ALGORITHM = "HmacSHA256";

    public boolean verify(String secret, String timestampHeader, String signatureHeader, byte[] body, Instant now, Duration tolerance) {
        if (secret == null || timestampHeader == null || signatureHeader == null || body == null) {
            return false;
        }
        long epochSeconds;
        try {
            epochSeconds = Long.parseLong(timestampHeader.trim());
        } catch (NumberFormatException ex) {
            return false;
        }
        if (Duration.between(Instant.ofEpochSecond(epochSeconds), now).abs().compareTo(tolerance) > 0) {
            return false;
        }
        String expected = SCHEME + "=" + sign(secret, timestampHeader.trim(), body);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signatureHeader.trim().getBytes(StandardCharsets.UTF_8));
    }

    /** Hex HMAC of {@code timestamp + "." + body}; also used by tests and the docs example. */
    public static String sign(String secret, String timestamp, byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(mac.doFinal(body));
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", ex);
        }
    }
}
