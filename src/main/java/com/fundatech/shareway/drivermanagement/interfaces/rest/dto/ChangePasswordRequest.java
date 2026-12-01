package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/v1/users/me/password}. The new password follows the same rules as a registration
 * password (length and one letter + one digit). The current password is validated by comparing its hash, so
 * no format rule is applied to it.
 */
public record ChangePasswordRequest(
        @NotBlank
        String currentPassword,

        @NotBlank @Size(min = 8, max = 72)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "must contain at least one letter and one number")
        String newPassword) {
}
