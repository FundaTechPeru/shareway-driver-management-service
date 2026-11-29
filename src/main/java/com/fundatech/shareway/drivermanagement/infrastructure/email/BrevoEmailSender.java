package com.fundatech.shareway.drivermanagement.infrastructure.email;

import java.util.List;
import java.util.Map;

import com.fundatech.shareway.drivermanagement.application.EmailDeliveryException;
import com.fundatech.shareway.drivermanagement.application.EmailSender;
import com.fundatech.shareway.drivermanagement.application.VerificationEmail;
import com.fundatech.shareway.drivermanagement.infrastructure.email.VerificationEmailTemplate.RenderedEmail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Sends the code through the Brevo transactional email API:
 * {@code POST https://api.brevo.com/v3/smtp/email} with the {@code api-key} header.
 * Only the recipient, purpose and HTTP status are logged, never the code.
 */
public class BrevoEmailSender implements EmailSender {

    static final String SEND_PATH = "/v3/smtp/email";
    static final String API_KEY_HEADER = "api-key";
    private static final Logger log = LoggerFactory.getLogger(BrevoEmailSender.class);
    private static final int MAX_LOGGED_BODY = 300;

    private final RestClient restClient;
    private final BrevoProperties properties;
    private final VerificationEmailTemplate template;

    public BrevoEmailSender(RestClient.Builder restClientBuilder, BrevoProperties properties,
                            VerificationEmailTemplate template) {
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .defaultHeader(API_KEY_HEADER, properties.apiKey())
                .build();
        this.properties = properties;
        this.template = template;
    }

    @Override
    public void send(VerificationEmail email) {
        RenderedEmail rendered = template.render(email);
        Map<String, Object> body = Map.of(
                "sender", Map.of("name", properties.senderName(), "email", properties.senderEmail()),
                "to", List.of(recipient(email)),
                "subject", rendered.subject(),
                "htmlContent", rendered.html(),
                "textContent", rendered.text(),
                "tags", List.of(email.purpose().name()));
        try {
            restClient.post()
                    .uri(SEND_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Sent {} email to {}", email.purpose(), email.to());
        } catch (RestClientResponseException ex) {
            log.error("Brevo rejected the {} email to {} with status {}: {}", email.purpose(), email.to(),
                    ex.getStatusCode().value(), truncate(ex.getResponseBodyAsString()));
            throw new EmailDeliveryException("The email provider rejected the message", ex);
        } catch (RestClientException ex) {
            log.error("Could not reach Brevo to send the {} email to {}: {}", email.purpose(), email.to(), ex.getMessage());
            throw new EmailDeliveryException("The email provider is not reachable", ex);
        }
    }

    private static Map<String, String> recipient(VerificationEmail email) {
        if (email.recipientName() == null || email.recipientName().isBlank()) {
            return Map.of("email", email.to());
        }
        return Map.of("email", email.to(), "name", email.recipientName());
    }

    private static String truncate(String value) {
        return value == null || value.length() <= MAX_LOGGED_BODY ? value : value.substring(0, MAX_LOGGED_BODY) + "...";
    }
}
