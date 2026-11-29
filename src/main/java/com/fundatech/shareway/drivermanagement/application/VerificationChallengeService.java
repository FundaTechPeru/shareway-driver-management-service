package com.fundatech.shareway.drivermanagement.application;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.application.ChallengeUnavailableException.Reason;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationChallenge;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import com.fundatech.shareway.drivermanagement.domain.repository.VerificationChallengeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opens, checks and resends one-time code challenges. Every method joins the caller's transaction, so a failed
 * email delivery rolls back the challenge (and, at registration, the new account). A wrong code is the exception:
 * the failed attempt must be kept, so {@link InvalidVerificationCodeException} does not roll back.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY, noRollbackFor = InvalidVerificationCodeException.class)
public class VerificationChallengeService {

    private final VerificationChallengeRepository challengeRepository;
    private final UserRepository userRepository;
    private final VerificationCodes codes;
    private final EmailSender emailSender;
    private final Clock clock;

    public VerificationChallengeService(VerificationChallengeRepository challengeRepository,
                                        UserRepository userRepository, VerificationCodes codes,
                                        EmailSender emailSender, Clock clock) {
        this.challengeRepository = challengeRepository;
        this.userRepository = userRepository;
        this.codes = codes;
        this.emailSender = emailSender;
        this.clock = clock;
    }

    /** Replaces any open challenge of the same user and purpose with a new one and emails its code. */
    public IssuedChallenge issue(User user, VerificationPurpose purpose) {
        Instant now = clock.instant();
        challengeRepository.findOpen(user.getId(), purpose).forEach(previous -> {
            previous.consume(now);
            challengeRepository.save(previous);
        });
        VerificationChallenge challenge = VerificationChallenge.open(user.getId(), purpose, now);
        String code = codes.generate();
        challenge.assignCode(codes.hash(challenge.getId(), code));
        challengeRepository.save(challenge);
        emailSender.send(new VerificationEmail(user.getEmail(), user.getFullName(), purpose, code, purpose.validity()));
        return new IssuedChallenge(challenge.getId(), purpose, user.maskedEmail(),
                challenge.secondsUntilExpiry(now), VerificationChallenge.RESEND_COOLDOWN.toSeconds());
    }

    /**
     * Checks a code and consumes the challenge when it matches.
     *
     * @return the owner of the challenge
     * @throws ChallengeUnavailableException    when the challenge is unknown, used, locked, expired or of another purpose
     * @throws InvalidVerificationCodeException when the code does not match (the attempt is recorded)
     */
    public User verify(UUID challengeId, String code, VerificationPurpose expectedPurpose) {
        Instant now = clock.instant();
        VerificationChallenge challenge = loadAnswerable(challengeId);
        if (challenge.getPurpose() != expectedPurpose) {
            throw new ChallengeUnavailableException(Reason.CHALLENGE_UNAVAILABLE);
        }
        if (challenge.isExpired(now)) {
            throw new ChallengeUnavailableException(Reason.CODE_EXPIRED);
        }
        if (!codes.matches(challenge.getId(), code, challenge.getCodeHash())) {
            int remaining = challenge.registerFailedAttempt();
            challengeRepository.save(challenge);
            throw new InvalidVerificationCodeException(remaining);
        }
        challenge.consume(now);
        challengeRepository.save(challenge);
        return userRepository.findById(challenge.getUserId())
                .orElseThrow(() -> new ChallengeUnavailableException(Reason.CHALLENGE_UNAVAILABLE));
    }

    /**
     * Sends a new code for the same challenge, invalidating the previous one. Allowed once the cooldown has passed
     * and up to {@link VerificationChallenge#MAX_RESENDS} times; it also works when the code has expired.
     */
    public ResentChallenge resend(UUID challengeId) {
        Instant now = clock.instant();
        VerificationChallenge challenge = loadAnswerable(challengeId);
        if (challenge.remainingResends() == 0) {
            throw ResendNotAllowedException.limitReached();
        }
        long wait = challenge.secondsUntilResend(now);
        if (wait > 0) {
            throw ResendNotAllowedException.cooldown(wait);
        }
        User user = userRepository.findById(challenge.getUserId())
                .orElseThrow(() -> new ChallengeUnavailableException(Reason.CHALLENGE_UNAVAILABLE));
        String code = codes.generate();
        challenge.resend(codes.hash(challenge.getId(), code), now);
        challengeRepository.save(challenge);
        emailSender.send(new VerificationEmail(user.getEmail(), user.getFullName(), challenge.getPurpose(), code,
                challenge.getPurpose().validity()));
        return new ResentChallenge(challenge.secondsUntilExpiry(now), VerificationChallenge.RESEND_COOLDOWN.toSeconds(),
                challenge.remainingResends());
    }

    private VerificationChallenge loadAnswerable(UUID challengeId) {
        VerificationChallenge challenge = challengeRepository.findByIdForUpdate(challengeId)
                .orElseThrow(() -> new ChallengeUnavailableException(Reason.CHALLENGE_UNAVAILABLE));
        if (challenge.isConsumed()) {
            throw new ChallengeUnavailableException(Reason.CHALLENGE_UNAVAILABLE);
        }
        if (challenge.isLocked()) {
            throw new ChallengeUnavailableException(Reason.CHALLENGE_LOCKED);
        }
        return challenge;
    }
}
