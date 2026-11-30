package com.fundatech.shareway.drivermanagement.bdd;

import java.util.concurrent.atomic.AtomicBoolean;

import com.fundatech.shareway.drivermanagement.application.TwoFactorPolicy;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * TWO_FACTOR_ENABLED for the tests, switchable per scenario. Off by default so the scenarios that are not about
 * two-factor login get the token straight from /auth/login.
 */
@Component
@Primary
public class SwitchableTwoFactorPolicy implements TwoFactorPolicy {

    private final AtomicBoolean enabled = new AtomicBoolean(false);

    @Override
    public boolean isEnabled() {
        return enabled.get();
    }

    public void set(boolean value) {
        enabled.set(value);
    }
}
