package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VerifyCodeRequest(
        @Schema(description = "Challenge returned by register or login")
        @NotNull
        UUID challengeId,

        @Schema(description = "6-digit code received by email", example = "042917")
        @NotBlank
        @Pattern(regexp = "^\\d{6}$", message = "must have exactly 6 digits")
        String code) {
}
