package com.fundatech.shareway.drivermanagement.application;

/** Timers of a challenge after a new code was sent, in seconds. */
public record ResentChallenge(long expiresIn, long resendAvailableIn, int remainingResends) {
}
