package com.fundatech.shareway.drivermanagement.infrastructure.email;

import java.util.List;
import java.util.Map;

import com.fundatech.shareway.drivermanagement.application.PasswordChangeNotifier;
import com.fundatech.shareway.drivermanagement.infrastructure.email.PasswordChangedEmailTemplate.RenderedEmail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Sends the "your password changed" notice through Brevo, the same way as the verification codes. The sender
 * never throws: a failed delivery is logged and swallowed, because the account service already saved the
 * password change and must not fail the request if Brevo is down.
 */
public class BrevoPasswordChangeNotifier implements PasswordChangeNotifier {

    private static final Logger log = LoggerFactory.getLogger(BrevoPasswordChangeNotifier.class);
    private static final String TAG = "PASSWORD_CHANGED";
    private static final int MAX_LOGGED_BODY = 300;

    private final RestClient restClient;
    private final BrevoProperties properties;
    private final PasswordChangedEmailTemplate template;

    public BrevoPasswordChangeNotifier(RestClient.Builder restClientBuilder, BrevoProperties properties,
                                       PasswordChangedEmailTemplate template) {
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .defaultHeader(BrevoEmailSender.API_KEY_HEADER, properties.apiKey())
                .build();
        this.properties = properties;
        this.template = template;
    }

    @Override
    public void notifyPasswordChanged(String email, String recipientName) {
        RenderedEmail rendered = template.render(recipientName);
        Map<String, Object> body = Map.of(
                "sender", Map.of("name", properties.senderName(), "email", properties.senderEmail()),
                "to", List.of(recipient(email, recipientName)),
                "subject", rendered.subject(),
                "htmlContent", rendered.html(),
                "textContent", rendered.text(),
                "tags", List.of(TAG));
        try {
            restClient.post()
                    .uri(BrevoEmailSender.SEND_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Sent {} email to {}", TAG, email);
        } catch (RestClientResponseException ex) {
            log.warn("Brevo rejected the {} email to {} with status {}: {}", TAG, email,
                    ex.getStatusCode().value(), truncate(ex.getResponseBodyAsString()));
        } catch (RestClientException ex) {
            log.warn("Could not reach Brevo to send the {} email to {}: {}", TAG, email, ex.getMessage());
        }
    }

    private static Map<String, String> recipient(String email, String recipientName) {
        if (recipientName == null || recipientName.isBlank()) {
            return Map.of("email", email);
        }
        return Map.of("email", email, "name", recipientName);
    }

    private static String truncate(String value) {
        return value == null || value.length() <= MAX_LOGGED_BODY ? value : value.substring(0, MAX_LOGGED_BODY) + "...";
    }
}
