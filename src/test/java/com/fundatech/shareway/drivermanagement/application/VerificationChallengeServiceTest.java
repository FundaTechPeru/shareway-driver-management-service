package com.fundatech.shareway.drivermanagement.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.application.ChallengeUnavailableException.Reason;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationChallenge;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import com.fundatech.shareway.drivermanagement.domain.repository.VerificationChallengeRepository;
import com.fundatech.shareway.drivermanagement.infrastructure.security.HmacVerificationCodes;
import com.fundatech.shareway.drivermanagement.infrastructure.security.VerificationProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class VerificationChallengeServiceTest {

    private final InMemoryChallenges challenges = new InMemoryChallenges();
    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final List<VerificationEmail> sent = new ArrayList<>();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-29T15:00:00Z"));
    private final VerificationChallengeService service = new VerificationChallengeService(challenges, userRepository,
            new HmacVerificationCodes(new VerificationProperties("unit-test-otp-secret-with-enough-length", true)),
            sent::add, clock);
    private User user;

    @BeforeEach
    void setUp() {
        user = User.registerPassenger("ana.torres@upc.edu.pe", "hash", "Ana Torres", "+51987654321");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        Mockito.when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
    }

    @Test
    void issueStoresOnlyTheHashAndEmailsTheCode() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.EMAIL_VERIFICATION);

        assertThat(issued.purpose()).isEqualTo(VerificationPurpose.EMAIL_VERIFICATION);
        assertThat(issued.maskedEmail()).isEqualTo("a***@upc.edu.pe");
        assertThat(issued.expiresIn()).isEqualTo(600);
        assertThat(issued.resendAvailableIn()).isEqualTo(60);
        assertThat(sent).singleElement().satisfies(email -> {
            assertThat(email.to()).isEqualTo("ana.torres@upc.edu.pe");
            assertThat(email.recipientName()).isEqualTo("Ana Torres");
            assertThat(email.code()).matches("\\d{6}");
            assertThat(email.validity()).isEqualTo(Duration.ofMinutes(10));
            assertThat(challenges.get(issued.challengeId()).getCodeHash()).hasSize(64).doesNotContain(email.code());
        });
    }

    @Test
    void loginCodesExpireInFiveMinutes() {
        assertThat(service.issue(user, VerificationPurpose.LOGIN_2FA).expiresIn()).isEqualTo(300);
    }

    @Test
    void issueInvalidatesTheOpenChallengeOfTheSamePurposeOnly() {
        IssuedChallenge emailChallenge = service.issue(user, VerificationPurpose.EMAIL_VERIFICATION);
        IssuedChallenge firstLogin = service.issue(user, VerificationPurpose.LOGIN_2FA);

        service.issue(user, VerificationPurpose.LOGIN_2FA);

        assertThat(challenges.get(firstLogin.challengeId()).isConsumed()).isTrue();
        assertThat(challenges.get(emailChallenge.challengeId()).isConsumed()).isFalse();
    }

    @Test
    void correctCodeConsumesTheChallengeAndReturnsTheOwner() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.LOGIN_2FA);

        User owner = service.verify(issued.challengeId(), lastCode(), VerificationPurpose.LOGIN_2FA);

        assertThat(owner).isSameAs(user);
        assertThat(challenges.get(issued.challengeId()).isConsumed()).isTrue();
        assertThatThrownBy(() -> service.verify(issued.challengeId(), lastCode(), VerificationPurpose.LOGIN_2FA))
                .isInstanceOfSatisfying(ChallengeUnavailableException.class,
                        ex -> assertThat(ex.getReason()).isEqualTo(Reason.CHALLENGE_UNAVAILABLE));
    }

    @Test
    void wrongCodeRecordsTheAttempt() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.LOGIN_2FA);

        assertThatThrownBy(() -> service.verify(issued.challengeId(), wrong(lastCode()), VerificationPurpose.LOGIN_2FA))
                .isInstanceOfSatisfying(InvalidVerificationCodeException.class,
                        ex -> assertThat(ex.getRemainingAttempts()).isEqualTo(4));
        assertThat(challenges.get(issued.challengeId()).getAttempts()).isEqualTo(1);
    }

    @Test
    void fiveWrongCodesLockTheChallengeEvenForTheRightCode() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.EMAIL_VERIFICATION);
        String code = lastCode();
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.verify(issued.challengeId(), wrong(code), VerificationPurpose.EMAIL_VERIFICATION))
                    .isInstanceOf(InvalidVerificationCodeException.class);
        }

        assertThatThrownBy(() -> service.verify(issued.challengeId(), code, VerificationPurpose.EMAIL_VERIFICATION))
                .isInstanceOfSatisfying(ChallengeUnavailableException.class,
                        ex -> assertThat(ex.getReason()).isEqualTo(Reason.CHALLENGE_LOCKED));
    }

    @Test
    void expiredCodeIsRejectedWithoutUsingAnAttempt() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.LOGIN_2FA);
        clock.advance(Duration.ofMinutes(5));

        assertThatThrownBy(() -> service.verify(issued.challengeId(), lastCode(), VerificationPurpose.LOGIN_2FA))
                .isInstanceOfSatisfying(ChallengeUnavailableException.class,
                        ex -> assertThat(ex.getReason()).isEqualTo(Reason.CODE_EXPIRED));
        assertThat(challenges.get(issued.challengeId()).getAttempts()).isZero();
    }

    @Test
    void codeForAnotherPurposeIsRejected() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.EMAIL_VERIFICATION);

        assertThatThrownBy(() -> service.verify(issued.challengeId(), lastCode(), VerificationPurpose.LOGIN_2FA))
                .isInstanceOf(ChallengeUnavailableException.class);
        assertThat(challenges.get(issued.challengeId()).isConsumed()).isFalse();
    }

    @Test
    void unknownChallengeIsUnavailable() {
        assertThatThrownBy(() -> service.verify(UUID.randomUUID(), "123456", VerificationPurpose.LOGIN_2FA))
                .isInstanceOfSatisfying(ChallengeUnavailableException.class,
                        ex -> assertThat(ex.getReason()).isEqualTo(Reason.CHALLENGE_UNAVAILABLE));
    }

    @Test
    void resendBeforeTheCooldownIsRejected() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.LOGIN_2FA);
        clock.advance(Duration.ofSeconds(45));

        assertThatThrownBy(() -> service.resend(issued.challengeId()))
                .isInstanceOfSatisfying(ResendNotAllowedException.class, ex -> {
                    assertThat(ex.getReason()).isEqualTo(ResendNotAllowedException.Reason.RESEND_COOLDOWN);
                    assertThat(ex.getRetryAfterSeconds()).isEqualTo(15);
                });
        assertThat(sent).hasSize(1);
    }

    @Test
    void resendAfterTheCooldownSendsANewCodeAndInvalidatesTheOldOne() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.LOGIN_2FA);
        String oldCode = lastCode();
        clock.advance(Duration.ofSeconds(60));

        ResentChallenge resent = service.resend(issued.challengeId());

        assertThat(resent.expiresIn()).isEqualTo(300);
        assertThat(resent.resendAvailableIn()).isEqualTo(60);
        assertThat(resent.remainingResends()).isEqualTo(2);
        assertThat(sent).hasSize(2);
        String newCode = lastCode();
        if (!newCode.equals(oldCode)) {
            assertThatThrownBy(() -> service.verify(issued.challengeId(), oldCode, VerificationPurpose.LOGIN_2FA))
                    .isInstanceOf(InvalidVerificationCodeException.class);
        }
        assertThat(service.verify(issued.challengeId(), newCode, VerificationPurpose.LOGIN_2FA)).isSameAs(user);
    }

    @Test
    void resendRevivesAnExpiredCode() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.EMAIL_VERIFICATION);
        clock.advance(Duration.ofMinutes(11));

        service.resend(issued.challengeId());

        assertThat(service.verify(issued.challengeId(), lastCode(), VerificationPurpose.EMAIL_VERIFICATION)).isSameAs(user);
    }

    @Test
    void allowsAtMostThreeResends() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.EMAIL_VERIFICATION);
        for (int i = 0; i < 3; i++) {
            clock.advance(Duration.ofSeconds(60));
            service.resend(issued.challengeId());
        }
        clock.advance(Duration.ofSeconds(60));

        assertThatThrownBy(() -> service.resend(issued.challengeId()))
                .isInstanceOfSatisfying(ResendNotAllowedException.class,
                        ex -> assertThat(ex.getReason()).isEqualTo(ResendNotAllowedException.Reason.RESEND_LIMIT_REACHED));
        assertThat(sent).hasSize(4);
    }

    @Test
    void resendOfALockedChallengeIsRejected() {
        IssuedChallenge issued = service.issue(user, VerificationPurpose.LOGIN_2FA);
        String code = lastCode();
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.verify(issued.challengeId(), wrong(code), VerificationPurpose.LOGIN_2FA))
                    .isInstanceOf(InvalidVerificationCodeException.class);
        }
        clock.advance(Duration.ofSeconds(60));

        assertThatThrownBy(() -> service.resend(issued.challengeId()))
                .isInstanceOfSatisfying(ChallengeUnavailableException.class,
                        ex -> assertThat(ex.getReason()).isEqualTo(Reason.CHALLENGE_LOCKED));
    }

    @Test
    void emailFailurePropagatesSoTheCallerRollsBack() {
        VerificationChallengeService failing = new VerificationChallengeService(challenges, userRepository,
                new HmacVerificationCodes(new VerificationProperties("unit-test-otp-secret-with-enough-length", true)),
                email -> {
                    throw new EmailDeliveryException("down");
                }, clock);

        assertThatThrownBy(() -> failing.issue(user, VerificationPurpose.EMAIL_VERIFICATION))
                .isInstanceOf(EmailDeliveryException.class);
    }

    private String lastCode() {
        return sent.getLast().code();
    }

    private static String wrong(String code) {
        return "%06d".formatted((Integer.parseInt(code) + 1) % 1_000_000);
    }

    private static final class InMemoryChallenges implements VerificationChallengeRepository {

        private final Map<UUID, VerificationChallenge> store = new LinkedHashMap<>();

        @Override
        public VerificationChallenge save(VerificationChallenge challenge) {
            store.put(challenge.getId(), challenge);
            return challenge;
        }

        @Override
        public Optional<VerificationChallenge> findByIdForUpdate(UUID id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<VerificationChallenge> findOpen(UUID userId, VerificationPurpose purpose) {
            return store.values().stream()
                    .filter(c -> c.getUserId().equals(userId) && c.getPurpose() == purpose && !c.isConsumed())
                    .toList();
        }

        VerificationChallenge get(UUID id) {
            return store.get(id);
        }
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
