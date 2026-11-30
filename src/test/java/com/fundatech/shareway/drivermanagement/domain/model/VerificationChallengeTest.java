package com.fundatech.shareway.drivermanagement.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class VerificationChallengeTest {

    private static final Instant NOW = Instant.parse("2026-11-29T15:00:00Z");

    @Test
    void emailVerificationCodesLastTenMinutesAndLoginCodesFive() {
        assertThat(open(VerificationPurpose.EMAIL_VERIFICATION).getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(10)));
        assertThat(open(VerificationPurpose.LOGIN_2FA).getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(5)));
    }

    @Test
    void opensWithARandomIdAndNoUsage() {
        VerificationChallenge first = open(VerificationPurpose.LOGIN_2FA);
        VerificationChallenge second = open(VerificationPurpose.LOGIN_2FA);

        assertThat(first.getId()).isNotNull().isNotEqualTo(second.getId());
        assertThat(first.getAttempts()).isZero();
        assertThat(first.getResendCount()).isZero();
        assertThat(first.getLastSentAt()).isEqualTo(NOW);
        assertThat(first.isConsumed()).isFalse();
        assertThat(first.remainingAttempts()).isEqualTo(5);
        assertThat(first.remainingResends()).isEqualTo(3);
    }

    @Test
    void expiresExactlyAtTheEndOfTheValidity() {
        VerificationChallenge challenge = open(VerificationPurpose.LOGIN_2FA);

        assertThat(challenge.isExpired(NOW.plus(Duration.ofMinutes(5)).minusMillis(1))).isFalse();
        assertThat(challenge.isExpired(NOW.plus(Duration.ofMinutes(5)))).isTrue();
        assertThat(challenge.secondsUntilExpiry(NOW)).isEqualTo(300);
        assertThat(challenge.secondsUntilExpiry(NOW.plus(Duration.ofMinutes(6)))).isZero();
    }

    @Test
    void locksAfterFiveFailedAttempts() {
        VerificationChallenge challenge = open(VerificationPurpose.EMAIL_VERIFICATION);

        for (int expectedRemaining = 4; expectedRemaining >= 1; expectedRemaining--) {
            assertThat(challenge.registerFailedAttempt()).isEqualTo(expectedRemaining);
            assertThat(challenge.isLocked()).isFalse();
        }
        assertThat(challenge.registerFailedAttempt()).isZero();
        assertThat(challenge.isLocked()).isTrue();
        assertThat(challenge.registerFailedAttempt()).isZero();
        assertThat(challenge.getAttempts()).isEqualTo(5);
    }

    @Test
    void consumeKeepsTheFirstTimestamp() {
        VerificationChallenge challenge = open(VerificationPurpose.LOGIN_2FA);

        challenge.consume(NOW.plusSeconds(10));
        challenge.consume(NOW.plusSeconds(20));

        assertThat(challenge.isConsumed()).isTrue();
        assertThat(challenge.getConsumedAt()).isEqualTo(NOW.plusSeconds(10));
    }

    @Test
    void resendCooldownIsSixtySecondsRoundedUp() {
        VerificationChallenge challenge = open(VerificationPurpose.LOGIN_2FA);

        assertThat(challenge.secondsUntilResend(NOW)).isEqualTo(60);
        assertThat(challenge.secondsUntilResend(NOW.plusMillis(59_001))).isEqualTo(1);
        assertThat(challenge.secondsUntilResend(NOW.plusSeconds(60))).isZero();
        assertThat(challenge.secondsUntilResend(NOW.plusSeconds(120))).isZero();
    }

    @Test
    void resendReplacesTheCodeAndRestartsTheValidityButKeepsTheAttempts() {
        VerificationChallenge challenge = open(VerificationPurpose.EMAIL_VERIFICATION);
        challenge.registerFailedAttempt();
        Instant later = NOW.plus(Duration.ofMinutes(12));

        challenge.resend("b".repeat(64), later);

        assertThat(challenge.getCodeHash()).isEqualTo("b".repeat(64));
        assertThat(challenge.getResendCount()).isEqualTo(1);
        assertThat(challenge.remainingResends()).isEqualTo(2);
        assertThat(challenge.getLastSentAt()).isEqualTo(later);
        assertThat(challenge.getExpiresAt()).isEqualTo(later.plus(Duration.ofMinutes(10)));
        assertThat(challenge.isExpired(later)).isFalse();
        assertThat(challenge.getAttempts()).isEqualTo(1);
    }

    private static VerificationChallenge open(VerificationPurpose purpose) {
        VerificationChallenge challenge = VerificationChallenge.open(UUID.randomUUID(), purpose, NOW);
        challenge.assignCode("a".repeat(64));
        return challenge;
    }
}
