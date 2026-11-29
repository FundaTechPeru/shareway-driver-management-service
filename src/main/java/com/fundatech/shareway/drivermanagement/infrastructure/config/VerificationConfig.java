package com.fundatech.shareway.drivermanagement.infrastructure.config;

import java.time.Clock;

import com.fundatech.shareway.drivermanagement.application.TwoFactorPolicy;
import com.fundatech.shareway.drivermanagement.infrastructure.security.VerificationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VerificationConfig {

    /** Time source for challenge expiry and resend cooldowns; replaceable in tests. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** TWO_FACTOR_ENABLED switch read once at startup. */
    @Bean
    public TwoFactorPolicy twoFactorPolicy(VerificationProperties properties) {
        boolean enabled = properties.twoFactorEnabled();
        return () -> enabled;
    }
}
