package com.fundatech.shareway.drivermanagement.application;

/** The code did not match; mapped to HTTP 401 with the attempts left. */
public class InvalidVerificationCodeException extends RuntimeException {

    private final int remainingAttempts;

    public InvalidVerificationCodeException(int remainingAttempts) {
        super("The verification code is incorrect");
        this.remainingAttempts = remainingAttempts;
    }

    public int getRemainingAttempts() {
        return remainingAttempts;
    }
}
