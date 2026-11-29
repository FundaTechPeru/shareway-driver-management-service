package com.fundatech.shareway.drivermanagement.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class HmacVerificationCodesTest {

    private static final String SECRET = "unit-test-otp-secret-with-enough-length-0123";

    private final HmacVerificationCodes codes = new HmacVerificationCodes(new VerificationProperties(SECRET, true));

    @Test
    void generatesSixDigitCodesThatVary() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String code = codes.generate();
            assertThat(code).matches("\\d{6}");
            generated.add(code);
        }
        assertThat(generated).hasSizeGreaterThan(190);
    }

    @Test
    void hashIsHexHmacSha256AndNeverTheCode() {
        UUID challengeId = UUID.randomUUID();

        String hash = codes.hash(challengeId, "042917");

        assertThat(hash).hasSize(64).matches("[0-9a-f]{64}").doesNotContain("042917");
        assertThat(codes.hash(challengeId, "042917")).isEqualTo(hash);
    }

    @Test
    void theSameCodeHashesDifferentlyInAnotherChallenge() {
        assertThat(codes.hash(UUID.randomUUID(), "042917")).isNotEqualTo(codes.hash(UUID.randomUUID(), "042917"));
    }

    @Test
    void matchesOnlyTheRightCodeForTheRightChallenge() {
        UUID challengeId = UUID.randomUUID();
        String hash = codes.hash(challengeId, "042917");

        assertThat(codes.matches(challengeId, "042917", hash)).isTrue();
        assertThat(codes.matches(challengeId, "042918", hash)).isFalse();
        assertThat(codes.matches(UUID.randomUUID(), "042917", hash)).isFalse();
        assertThat(codes.matches(challengeId, null, hash)).isFalse();
        assertThat(codes.matches(challengeId, "042917", "not-hex")).isFalse();
    }

    @Test
    void aDifferentSecretDoesNotMatch() {
        UUID challengeId = UUID.randomUUID();
        HmacVerificationCodes other = new HmacVerificationCodes(
                new VerificationProperties("another-otp-secret-with-enough-length-9876", true));

        assertThat(other.matches(challengeId, "042917", codes.hash(challengeId, "042917"))).isFalse();
    }

    @Test
    void refusesAMissingSecret() {
        assertThatThrownBy(() -> new HmacVerificationCodes(new VerificationProperties(" ", true)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("OTP_SECRET");
    }
}
