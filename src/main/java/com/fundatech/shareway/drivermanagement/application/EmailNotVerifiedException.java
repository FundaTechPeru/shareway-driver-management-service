package com.fundatech.shareway.drivermanagement.application;

/**
 * The password was correct but the email is not verified yet. A fresh email verification code was sent;
 * mapped to HTTP 403 with code EMAIL_NOT_VERIFIED.
 */
public class EmailNotVerifiedException extends RuntimeException {

    private final transient IssuedChallenge challenge;

    public EmailNotVerifiedException(IssuedChallenge challenge) {
        super("Email address is not verified. We sent you a new verification code.");
        this.challenge = challenge;
    }

    public IssuedChallenge getChallenge() {
        return challenge;
    }
}
