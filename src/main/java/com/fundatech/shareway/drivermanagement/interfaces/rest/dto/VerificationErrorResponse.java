package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fundatech.shareway.drivermanagement.application.IssuedChallenge;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.shared.exception.ErrorResponse.FieldErrorDetail;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.HttpStatus;

/**
 * The usual error body plus a machine-readable {@code code} and, depending on the error, the attempts left
 * (401) or the new email verification challenge (403 EMAIL_NOT_VERIFIED). Absent fields are omitted.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Error of the verification flow")
public record VerificationErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldErrorDetail> fieldErrors,
        @Schema(description = "INVALID_CODE, CODE_EXPIRED, CHALLENGE_LOCKED, CHALLENGE_UNAVAILABLE, RESEND_COOLDOWN, "
                + "RESEND_LIMIT_REACHED, EMAIL_NOT_VERIFIED or EMAIL_DELIVERY_FAILED")
        String code,
        @Schema(description = "Only for INVALID_CODE", example = "4") Integer remainingAttempts,
        @Schema(description = "Only for EMAIL_NOT_VERIFIED") UUID challengeId,
        @Schema(description = "Only for EMAIL_NOT_VERIFIED") VerificationPurpose purpose,
        @Schema(description = "Only for EMAIL_NOT_VERIFIED", example = "l***@upc.edu.pe") String maskedEmail,
        @Schema(description = "Only for EMAIL_NOT_VERIFIED", example = "600") Long expiresIn,
        @Schema(description = "Seconds until a new code can be requested (EMAIL_NOT_VERIFIED and RESEND_COOLDOWN)",
                example = "60") Long resendAvailableIn) {

    public static VerificationErrorResponse of(HttpStatus status, String code, String message, String path) {
        return new VerificationErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message, path,
                List.of(), code, null, null, null, null, null, null);
    }

    public VerificationErrorResponse withRemainingAttempts(int remaining) {
        return new VerificationErrorResponse(timestamp, status, error, message, path, fieldErrors, code, remaining,
                challengeId, purpose, maskedEmail, expiresIn, resendAvailableIn);
    }

    public VerificationErrorResponse withResendAvailableIn(long seconds) {
        return new VerificationErrorResponse(timestamp, status, error, message, path, fieldErrors, code,
                remainingAttempts, challengeId, purpose, maskedEmail, expiresIn, seconds);
    }

    public VerificationErrorResponse withChallenge(IssuedChallenge challenge) {
        return new VerificationErrorResponse(timestamp, status, error, message, path, fieldErrors, code,
                remainingAttempts, challenge.challengeId(), challenge.purpose(), challenge.maskedEmail(),
                challenge.expiresIn(), challenge.resendAvailableIn());
    }
}
