package com.fundatech.shareway.drivermanagement.application;

/**
 * Whether login requires the emailed second factor (TWO_FACTOR_ENABLED). Email verification at registration is
 * always required regardless of this switch.
 */
@FunctionalInterface
public interface TwoFactorPolicy {

    boolean isEnabled();
}
