package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.application.IssuedChallenge;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Login accepted the password and sent a second-factor code (HTTP 202)")
public record ChallengeResponse(
        @Schema(example = "true") boolean twoFactorRequired,
        VerificationPurpose purpose,
        UUID challengeId,
        @Schema(example = "l***@upc.edu.pe") String maskedEmail,
        @Schema(description = "Seconds the code stays valid", example = "300") long expiresIn,
        @Schema(description = "Seconds until a new code can be requested", example = "60") long resendAvailableIn) {

    public static ChallengeResponse twoFactor(IssuedChallenge challenge) {
        return new ChallengeResponse(true, challenge.purpose(), challenge.challengeId(), challenge.maskedEmail(),
                challenge.expiresIn(), challenge.resendAvailableIn());
    }
}
