package com.fundatech.shareway.drivermanagement.application;

/** Outcome of a correct password: either the session token or a second-factor challenge. */
public sealed interface LoginResult {

    record Authenticated(AccessToken token) implements LoginResult {
    }

    record TwoFactorRequired(IssuedChallenge challenge) implements LoginResult {
    }
}
