package com.fundatech.shareway.drivermanagement.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param otpSecret         HMAC key for one-time codes (OTP_SECRET)
 * @param twoFactorEnabled  whether login asks for an emailed code (TWO_FACTOR_ENABLED)
 */
@ConfigurationProperties(prefix = "app.verification")
public record VerificationProperties(String otpSecret, boolean twoFactorEnabled) {
}
