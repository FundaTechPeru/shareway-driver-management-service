package com.fundatech.shareway.drivermanagement.application;

import com.fundatech.shareway.drivermanagement.domain.model.User;

/**
 * A new account and the email verification challenge sent to it. The challenge is {@code null} only when
 * {@code app.auth.auto-verify-email=true}, a seeding switch that creates accounts already verified; in that
 * case no code was sent and nothing needs to be confirmed.
 */
public record Registration(User user, IssuedChallenge challenge) {
}
