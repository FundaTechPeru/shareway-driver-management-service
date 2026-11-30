package com.fundatech.shareway.drivermanagement.application;

import java.util.UUID;

/**
 * Port for generating one-time codes and checking them against the stored HMAC, so the code itself is never stored.
 */
public interface VerificationCodes {

    /** A uniformly random 6-digit code, left-padded with zeros. */
    String generate();

    /** HMAC of the code bound to the challenge id, as lowercase hex. */
    String hash(UUID challengeId, String code);

    /** Constant-time comparison of the HMAC of {@code code} with {@code expectedHash}. */
    boolean matches(UUID challengeId, String code, String expectedHash);
}
