package com.fundatech.shareway.drivermanagement.application;

/**
 * Port for the "your ShareWay password changed" notification. It is a different kind of message than the
 * one-time code emails ({@link EmailSender}): no code, no expiry, just a security notice. Implementations
 * must not throw: a failed send is logged, and the password change still stands.
 */
public interface PasswordChangeNotifier {

    /**
     * @param email         the current (post-change) address of the account
     * @param recipientName the full name, for the greeting; may be blank
     */
    void notifyPasswordChanged(String email, String recipientName);
}
