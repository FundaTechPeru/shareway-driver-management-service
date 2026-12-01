package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import java.time.Instant;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.application.IssuedChallenge;
import com.fundatech.shareway.drivermanagement.application.Registration;
import com.fundatech.shareway.drivermanagement.domain.model.DriverStatus;
import com.fundatech.shareway.drivermanagement.domain.model.Role;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The new account (same fields as before, so existing clients keep working) plus the email verification challenge.
 */
@Schema(description = "Account created pending email verification (HTTP 201)")
public record RegistrationResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        Role role,
        DriverStatus driverStatus,
        boolean emailVerified,
        Instant createdAt,
        @Schema(description = "Same as id") UUID userId,
        @Schema(example = "true") boolean emailVerificationRequired,
        VerificationPurpose purpose,
        UUID challengeId,
        @Schema(example = "a***@upc.edu.pe") String maskedEmail,
        @Schema(description = "Seconds the code stays valid", example = "600") long expiresIn,
        @Schema(description = "Seconds until a new code can be requested", example = "60") long resendAvailableIn) {

    public static RegistrationResponse from(Registration registration) {
        User user = registration.user();
        IssuedChallenge challenge = registration.challenge();
        if (challenge == null) {
            return new RegistrationResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                    user.getRole(), user.getDriverStatus(), user.isEmailVerified(), user.getCreatedAt(), user.getId(),
                    false, null, null, user.maskedEmail(), 0L, 0L);
        }
        return new RegistrationResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                user.getRole(), user.getDriverStatus(), user.isEmailVerified(), user.getCreatedAt(), user.getId(),
                true, challenge.purpose(), challenge.challengeId(), challenge.maskedEmail(), challenge.expiresIn(),
                challenge.resendAvailableIn());
    }
}
