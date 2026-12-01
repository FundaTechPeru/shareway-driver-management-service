package com.fundatech.shareway.drivermanagement.application;

/** The "new" password is the same as the current one. Mapped to 422 {@code PASSWORD_UNCHANGED}. */
public class PasswordUnchangedException extends RuntimeException {

    public PasswordUnchangedException() {
        super("The new password must be different from the current one");
    }
}
