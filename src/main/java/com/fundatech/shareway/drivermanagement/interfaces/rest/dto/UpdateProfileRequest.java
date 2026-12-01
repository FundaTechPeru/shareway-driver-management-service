package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import com.fundatech.shareway.drivermanagement.application.UpdateProfileCommand;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PATCH /api/v1/users/me}. Both fields are optional; {@code null} keeps the current value, so
 * the UI can send only what changed. Empty strings ({@code ""}) are not accepted and at least one field must
 * be present. Email is not editable here: changing it would need a new verification flow.
 */
public record UpdateProfileRequest(
        @Schema(example = "Leonardo Cumba")
        @Size(min = 1, max = 100)
        String fullName,

        @Schema(example = "987654321")
        @Pattern(regexp = "^\\+?\\d{9,15}$", message = "must have 9 to 15 digits with an optional leading +")
        String phone) {

    @AssertTrue(message = "at least one of fullName or phone must be provided")
    @JsonIgnore
    @Schema(hidden = true)
    public boolean isAtLeastOneFieldPresent() {
        return fullName != null || phone != null;
    }

    public UpdateProfileCommand toCommand() {
        return new UpdateProfileCommand(fullName, phone);
    }
}
