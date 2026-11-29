package com.fundatech.shareway.drivermanagement.infrastructure.security;

import java.util.Arrays;
import java.util.Set;

import jakarta.annotation.PostConstruct;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start in production with a missing, short or example OTP secret. Whoever knows it can test all
 * one million codes offline against a leaked hash, so it must be a strong value of its own (never the JWT secret).
 * The check is relaxed under the dev, test and local profiles.
 */
@Component
public class OtpSecretValidator {

    /** The development example value; it is copied in application-dev.properties and must stay in sync. */
    static final String EXAMPLE_SECRET = "dev-only-shareway-otp-secret-change-me-0000";
    private static final Set<String> RELAXED_PROFILES = Set.of("dev", "test", "local");
    private static final int MIN_SECRET_LENGTH = 32;

    private final VerificationProperties properties;
    private final JwtProperties jwtProperties;
    private final Environment environment;

    public OtpSecretValidator(VerificationProperties properties, JwtProperties jwtProperties, Environment environment) {
        this.properties = properties;
        this.jwtProperties = jwtProperties;
        this.environment = environment;
    }

    @PostConstruct
    void validate() {
        if (Arrays.stream(environment.getActiveProfiles()).anyMatch(RELAXED_PROFILES::contains)) {
            return;
        }
        String secret = properties.otpSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("OTP_SECRET must be set in production. Configure it with a strong random "
                    + "value of at least " + MIN_SECRET_LENGTH + " characters.");
        }
        if (EXAMPLE_SECRET.equals(secret)) {
            throw new IllegalStateException("OTP_SECRET is still the development example value. Set a strong, unique "
                    + "OTP_SECRET in production.");
        }
        if (secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException("OTP_SECRET is too short; use at least " + MIN_SECRET_LENGTH + " characters.");
        }
        if (secret.equals(jwtProperties.secret())) {
            throw new IllegalStateException("OTP_SECRET must be different from JWT_SECRET.");
        }
    }
}
