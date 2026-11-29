package com.fundatech.shareway.drivermanagement.application;

import com.fundatech.shareway.drivermanagement.domain.model.User;

/** A new account, still unverified, and the email verification challenge sent to it. */
public record Registration(User user, IssuedChallenge challenge) {
}
