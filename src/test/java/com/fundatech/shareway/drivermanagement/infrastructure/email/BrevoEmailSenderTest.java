package com.fundatech.shareway.drivermanagement.infrastructure.email;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;

import com.fundatech.shareway.drivermanagement.application.EmailDeliveryException;
import com.fundatech.shareway.drivermanagement.application.VerificationEmail;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BrevoEmailSenderTest {

    private static final BrevoProperties PROPERTIES =
            new BrevoProperties("xkeysib-test", "no-reply@shareway.pe", "ShareWay", "https://api.brevo.com");
    private static final VerificationEmail EMAIL = new VerificationEmail("ana.torres@upc.edu.pe", "Ana Torres",
            VerificationPurpose.EMAIL_VERIFICATION, "042917", Duration.ofMinutes(10));

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final BrevoEmailSender sender = new BrevoEmailSender(builder, PROPERTIES, new VerificationEmailTemplate());

    @Test
    void postsTheMessageToTheBrevoTransactionalEmailApi() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "xkeysib-test"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.sender.email").value("no-reply@shareway.pe"))
                .andExpect(jsonPath("$.sender.name").value("ShareWay"))
                .andExpect(jsonPath("$.to[0].email").value("ana.torres@upc.edu.pe"))
                .andExpect(jsonPath("$.to[0].name").value("Ana Torres"))
                .andExpect(jsonPath("$.subject").value("Confirma tu correo en ShareWay"))
                .andExpect(jsonPath("$.htmlContent", containsString("042917")))
                .andExpect(jsonPath("$.htmlContent", containsString("#0F5F73")))
                .andExpect(jsonPath("$.textContent", containsString("042917")))
                .andExpect(jsonPath("$.tags[0]").value("EMAIL_VERIFICATION"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"messageId\":\"<abc@smtp-relay.mailin.fr>\"}"));

        sender.send(EMAIL);

        server.verify();
    }

    @Test
    void sendsTheLoginTemplateForTwoFactorCodes() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(jsonPath("$.subject").value("Tu código para iniciar sesión en ShareWay"))
                .andRespond(withSuccess());

        sender.send(new VerificationEmail("luis.rojas@upc.edu.pe", "Luis Rojas", VerificationPurpose.LOGIN_2FA,
                "123456", Duration.ofMinutes(5)));

        server.verify();
    }

    @Test
    void rejectedRequestBecomesADeliveryFailure() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"unauthorized\",\"message\":\"Key not found\"}"));

        assertThatThrownBy(() -> sender.send(EMAIL)).isInstanceOf(EmailDeliveryException.class);
    }

    @Test
    void providerOutageBecomesADeliveryFailure() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email")).andRespond(withServerError());

        assertThatThrownBy(() -> sender.send(EMAIL)).isInstanceOf(EmailDeliveryException.class);
    }
}
