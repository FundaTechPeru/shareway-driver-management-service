package com.fundatech.shareway.drivermanagement.application;

/**
 * The password the user typed to confirm a sensitive action does not match the one stored for the account.
 * Thrown by "change password" and "delete account". Mapped to 422 {@code INVALID_CURRENT_PASSWORD}; a 401 would
 * log the user out, which is not the intent.
 */
public class InvalidCurrentPasswordException extends RuntimeException {

    public InvalidCurrentPasswordException() {
        super("The current password is not correct");
    }
}
