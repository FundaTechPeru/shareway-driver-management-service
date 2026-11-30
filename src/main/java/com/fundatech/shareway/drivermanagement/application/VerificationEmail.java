package com.fundatech.shareway.drivermanagement.application;

import java.time.Duration;

import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;

/** A one-time code message: who receives it, why, the code and how long it stays valid. */
public record VerificationEmail(String to, String recipientName, VerificationPurpose purpose, String code,
                                Duration validity) {

    @Override
    public String toString() {
        // Never expose the code through logging or debugging output.
        return "VerificationEmail[to=" + to + ", purpose=" + purpose + "]";
    }
}
