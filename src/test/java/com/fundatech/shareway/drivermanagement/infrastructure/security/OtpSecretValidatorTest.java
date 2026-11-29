package com.fundatech.shareway.drivermanagement.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class OtpSecretValidatorTest {

    private static final String STRONG_SECRET = "a-strong-production-otp-secret-with-enough-length";
    private static final String JWT_SECRET = "a-strong-production-jwt-secret-with-enough-length";

    @Test
    void failsWhenSecretIsMissingInProduction() {
        assertThatThrownBy(() -> validate("", "prod"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("OTP_SECRET must be set");
    }

    @Test
    void failsWhenSecretIsStillTheDevelopmentExample() {
        assertThatThrownBy(() -> validate(OtpSecretValidator.EXAMPLE_SECRET))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("example value");
    }

    @Test
    void failsWhenSecretIsTooShort() {
        assertThatThrownBy(() -> validate("short-secret", "prod"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("too short");
    }

    @Test
    void failsWhenSecretReusesTheJwtSecret() {
        assertThatThrownBy(() -> validate(JWT_SECRET, "prod"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different from JWT_SECRET");
    }

    @Test
    void acceptsAStrongSecretInProduction() {
        assertThatCode(() -> validate(STRONG_SECRET, "prod")).doesNotThrowAnyException();
    }

    @Test
    void acceptsTheExampleSecretUnderTheDevProfile() {
        assertThatCode(() -> validate(OtpSecretValidator.EXAMPLE_SECRET, "dev")).doesNotThrowAnyException();
    }

    private static void validate(String secret, String... profiles) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        new OtpSecretValidator(new VerificationProperties(secret, true), new JwtProperties(JWT_SECRET, 60), environment)
                .validate();
    }
}
