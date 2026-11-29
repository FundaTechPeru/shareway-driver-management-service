package com.fundatech.shareway.drivermanagement.domain.model;

import java.time.Duration;

/**
 * Why a one-time code was sent. Each purpose has its own validity window.
 */
public enum VerificationPurpose {

    /** Confirms that the email given at registration exists and belongs to the user. */
    EMAIL_VERIFICATION(Duration.ofMinutes(10)),

    /** Second factor after a correct password at login. */
    LOGIN_2FA(Duration.ofMinutes(5));

    private final Duration validity;

    VerificationPurpose(Duration validity) {
        this.validity = validity;
    }

    public Duration validity() {
        return validity;
    }
}
