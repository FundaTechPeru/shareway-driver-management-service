package com.fundatech.shareway.drivermanagement.application;

/** A resend came too soon or after the resend limit; mapped to HTTP 429. */
public class ResendNotAllowedException extends RuntimeException {

    public enum Reason {
        RESEND_COOLDOWN,
        RESEND_LIMIT_REACHED
    }

    private final Reason reason;
    private final long retryAfterSeconds;

    private ResendNotAllowedException(Reason reason, String message, long retryAfterSeconds) {
        super(message);
        this.reason = reason;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public static ResendNotAllowedException cooldown(long retryAfterSeconds) {
        return new ResendNotAllowedException(Reason.RESEND_COOLDOWN,
                "Please wait before requesting a new code", retryAfterSeconds);
    }

    public static ResendNotAllowedException limitReached() {
        return new ResendNotAllowedException(Reason.RESEND_LIMIT_REACHED,
                "You have reached the maximum number of new codes. Start again to receive a new code.", 0);
    }

    public Reason getReason() {
        return reason;
    }

    /** Seconds to wait for a cooldown; 0 when the limit was reached. */
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
