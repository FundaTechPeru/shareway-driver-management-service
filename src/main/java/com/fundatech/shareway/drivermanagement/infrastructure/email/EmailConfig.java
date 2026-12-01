package com.fundatech.shareway.drivermanagement.infrastructure.email;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;

import com.fundatech.shareway.drivermanagement.application.EmailSender;
import com.fundatech.shareway.drivermanagement.application.PasswordChangeNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Chooses the email adapter: Brevo when BREVO_API_KEY is set, the console otherwise. Outside the dev, test and
 * local profiles the service refuses to start without Brevo, because nobody could register or log in.
 */
@Configuration
public class EmailConfig {

    private static final Logger log = LoggerFactory.getLogger(EmailConfig.class);
    private static final Set<String> RELAXED_PROFILES = Set.of("dev", "test", "local");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    public EmailSender emailSender(BrevoProperties properties, VerificationEmailTemplate template, Environment environment) {
        if (properties.hasApiKey()) {
            if (properties.senderEmail() == null || properties.senderEmail().isBlank()) {
                throw new IllegalStateException("BREVO_SENDER_EMAIL must be set when BREVO_API_KEY is set. Use a sender "
                        + "address verified in Brevo.");
            }
            return new BrevoEmailSender(RestClient.builder().requestFactory(requestFactory()), properties, template);
        }
        if (Arrays.stream(environment.getActiveProfiles()).noneMatch(RELAXED_PROFILES::contains)) {
            throw new IllegalStateException("BREVO_API_KEY and BREVO_SENDER_EMAIL must be set in production to send "
                    + "verification codes. Without them only the dev, test and local profiles can start.");
        }
        log.warn("BREVO_API_KEY is not set: verification codes are printed to the console instead of emailed");
        return new ConsoleEmailSender();
    }

    /**
     * Picks the adapter for the "password changed" notification with the same rules as {@link #emailSender}:
     * Brevo when it is configured, the console otherwise. Account service wraps every call in a try-catch, so
     * a provider outage cannot block a password change.
     */
    @Bean
    public PasswordChangeNotifier passwordChangeNotifier(BrevoProperties properties,
                                                         PasswordChangedEmailTemplate template) {
        if (properties.hasApiKey()) {
            return new BrevoPasswordChangeNotifier(RestClient.builder().requestFactory(requestFactory()),
                    properties, template);
        }
        return new ConsolePasswordChangeNotifier();
    }

    private static JdkClientHttpRequestFactory requestFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }
}
