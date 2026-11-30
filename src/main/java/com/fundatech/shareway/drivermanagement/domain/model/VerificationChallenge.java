package com.fundatech.shareway.drivermanagement.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A one-time code sent by email, either to verify the email address or as the second login factor.
 * Only the HMAC of the code is stored. A challenge is single use, expires after the purpose validity,
 * locks after {@link #MAX_ATTEMPTS} wrong codes and allows {@link #MAX_RESENDS} resends spaced by
 * {@link #RESEND_COOLDOWN}; every resend replaces the previous code.
 */
@Entity
@Table(name = "verification_challenges",
        indexes = @Index(name = "idx_verification_challenges_user_purpose", columnList = "user_id, purpose"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VerificationChallenge {

    public static final int MAX_ATTEMPTS = 5;
    public static final int MAX_RESENDS = 3;
    public static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VerificationPurpose purpose;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "resend_count", nullable = false)
    private int resendCount;

    @Column(name = "last_sent_at", nullable = false)
    private Instant lastSentAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    private VerificationChallenge(UUID id, UUID userId, VerificationPurpose purpose, Instant now) {
        this.id = Objects.requireNonNull(id);
        this.userId = Objects.requireNonNull(userId);
        this.purpose = Objects.requireNonNull(purpose);
        this.createdAt = now;
        this.lastSentAt = now;
        this.expiresAt = now.plus(purpose.validity());
    }

    /**
     * Opens a challenge. The id is generated first because it is part of the HMAC input, so the code hash is
     * set right after with {@link #assignCode(String)}.
     */
    public static VerificationChallenge open(UUID userId, VerificationPurpose purpose, Instant now) {
        return new VerificationChallenge(UUID.randomUUID(), userId, purpose, now);
    }

    public void assignCode(String codeHash) {
        this.codeHash = Objects.requireNonNull(codeHash);
    }

    public boolean isConsumed() {
        return consumedAt != null;
    }

    public boolean isLocked() {
        return attempts >= MAX_ATTEMPTS;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public int remainingAttempts() {
        return Math.max(0, MAX_ATTEMPTS - attempts);
    }

    public int remainingResends() {
        return Math.max(0, MAX_RESENDS - resendCount);
    }

    /** Records a wrong code and returns the attempts left; at zero the challenge is locked. */
    public int registerFailedAttempt() {
        if (!isLocked()) {
            attempts++;
        }
        return remainingAttempts();
    }

    /** Marks the challenge as used after a correct code, or as replaced when a newer one is opened. */
    public void consume(Instant now) {
        if (consumedAt == null) {
            consumedAt = now;
        }
    }

    /** Seconds until a resend is allowed, rounded up (0 when allowed now). */
    public long secondsUntilResend(Instant now) {
        Duration left = Duration.between(now, lastSentAt.plus(RESEND_COOLDOWN));
        if (left.isNegative() || left.isZero()) {
            return 0;
        }
        return left.toSeconds() + (left.toNanosPart() > 0 ? 1 : 0);
    }

    /**
     * Replaces the code with a new one and restarts the validity window. Failed attempts are kept, so resending
     * does not grant extra guesses.
     */
    public void resend(String newCodeHash, Instant now) {
        this.codeHash = Objects.requireNonNull(newCodeHash);
        this.resendCount++;
        this.lastSentAt = now;
        this.expiresAt = now.plus(purpose.validity());
    }

    /** Seconds the current code remains valid (0 when expired). */
    public long secondsUntilExpiry(Instant now) {
        return isExpired(now) ? 0 : Duration.between(now, expiresAt).toSeconds();
    }
}
