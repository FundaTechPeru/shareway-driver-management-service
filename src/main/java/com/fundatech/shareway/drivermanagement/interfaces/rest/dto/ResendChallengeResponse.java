package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import com.fundatech.shareway.drivermanagement.application.ResentChallenge;
import io.swagger.v3.oas.annotations.media.Schema;

public record ResendChallengeResponse(
        @Schema(description = "Seconds the new code stays valid", example = "600") long expiresIn,
        @Schema(description = "Seconds until another code can be requested", example = "60") long resendAvailableIn,
        @Schema(description = "New codes that can still be requested for this challenge", example = "2") int remainingResends) {

    public static ResendChallengeResponse from(ResentChallenge resent) {
        return new ResendChallengeResponse(resent.expiresIn(), resent.resendAvailableIn(), resent.remainingResends());
    }
}
