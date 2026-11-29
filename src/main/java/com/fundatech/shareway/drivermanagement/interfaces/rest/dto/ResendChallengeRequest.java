package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record ResendChallengeRequest(@NotNull UUID challengeId) {
}
