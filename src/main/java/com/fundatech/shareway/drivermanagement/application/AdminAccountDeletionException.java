package com.fundatech.shareway.drivermanagement.application;

/**
 * An administrator tried to delete their own account from the self-service endpoint. Admin accounts must be
 * managed by another administrator, never from the regular "my account" screen, so this is refused with
 * 403 {@code ADMIN_ACCOUNT}.
 */
public class AdminAccountDeletionException extends RuntimeException {

    public AdminAccountDeletionException() {
        super("Administrator accounts cannot be deleted from this endpoint");
    }
}
