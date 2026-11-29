package com.fundatech.shareway.drivermanagement.infrastructure.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Brevo transactional email settings. The sender address must be verified in the Brevo account.
 *
 * @param apiKey      BREVO_API_KEY; when empty the console sender is used (dev/test/local profiles only)
 * @param senderEmail BREVO_SENDER_EMAIL
 * @param senderName  BREVO_SENDER_NAME, "ShareWay" by default
 * @param baseUrl     Brevo API base URL, overridable for tests
 */
@ConfigurationProperties(prefix = "app.brevo")
public record BrevoProperties(String apiKey, String senderEmail, String senderName, String baseUrl) {

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
