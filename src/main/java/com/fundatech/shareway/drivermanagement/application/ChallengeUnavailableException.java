package com.fundatech.shareway.drivermanagement.application;

/** The challenge can no longer be answered; mapped to HTTP 410. */
public class ChallengeUnavailableException extends RuntimeException {

    public enum Reason {
        /** The code validity window has passed; a resend issues a new code. */
        CODE_EXPIRED,
        /** Too many wrong codes; the user has to start over (log in or register again). */
        CHALLENGE_LOCKED,
        /** Unknown, already used, replaced by a newer challenge, or meant for another endpoint. */
        CHALLENGE_UNAVAILABLE
    }

    private final Reason reason;

    public ChallengeUnavailableException(Reason reason) {
        super(switch (reason) {
            case CODE_EXPIRED -> "The verification code has expired. Request a new code.";
            case CHALLENGE_LOCKED -> "Too many incorrect attempts. Start again to receive a new code.";
            case CHALLENGE_UNAVAILABLE -> "This verification is no longer valid. Start again to receive a new code.";
        });
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
