package com.fundatech.shareway.drivermanagement.infrastructure.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.fundatech.shareway.drivermanagement.application.VerificationCodes;
import org.springframework.stereotype.Component;

/**
 * One-time codes with the JDK crypto primitives: {@link SecureRandom} for the 6 digits, HMAC-SHA256 keyed with
 * OTP_SECRET for storage and {@link MessageDigest#isEqual} for a constant-time comparison. The HMAC input is
 * {@code challengeId + ":" + code}, so the same code gives a different hash in every challenge.
 */
@Component
public class HmacVerificationCodes implements VerificationCodes {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int CODE_SPACE = 1_000_000;

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;

    public HmacVerificationCodes(VerificationProperties properties) {
        String secret = properties.otpSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("app.verification.otp-secret is not set. Provide the OTP_SECRET "
                    + "environment variable (or run with the dev profile for the development default).");
        }
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    @Override
    public String generate() {
        return "%06d".formatted(random.nextInt(CODE_SPACE));
    }

    @Override
    public String hash(UUID challengeId, String code) {
        return HexFormat.of().formatHex(mac(challengeId, code));
    }

    @Override
    public boolean matches(UUID challengeId, String code, String expectedHash) {
        if (code == null || expectedHash == null) {
            return false;
        }
        byte[] expected;
        try {
            expected = HexFormat.of().parseHex(expectedHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        return MessageDigest.isEqual(mac(challengeId, code), expected);
    }

    private byte[] mac(UUID challengeId, String code) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal((challengeId + ":" + code).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA256 is not available", ex);
        }
    }
}
