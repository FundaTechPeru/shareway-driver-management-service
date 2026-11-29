package com.fundatech.shareway.drivermanagement.application;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;

/** What a client needs to show the code screen: the challenge to answer and its timers in seconds. */
public record IssuedChallenge(UUID challengeId, VerificationPurpose purpose, String maskedEmail,
                              long expiresIn, long resendAvailableIn) {
}
