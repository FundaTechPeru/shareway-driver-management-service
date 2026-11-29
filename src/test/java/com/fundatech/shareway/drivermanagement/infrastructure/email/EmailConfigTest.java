package com.fundatech.shareway.drivermanagement.infrastructure.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fundatech.shareway.drivermanagement.application.EmailSender;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class EmailConfigTest {

    private static final String BASE_URL = "https://api.brevo.com";

    @Test
    void usesBrevoWhenTheApiKeyIsSet() {
        EmailSender sender = create(new BrevoProperties("xkeysib-test", "no-reply@shareway.pe", "ShareWay", BASE_URL), "prod");

        assertThat(sender).isInstanceOf(BrevoEmailSender.class);
    }

    @Test
    void printsCodesToTheConsoleUnderTheDevProfileWithoutAnApiKey() {
        EmailSender sender = create(new BrevoProperties("", "", "ShareWay", BASE_URL), "dev");

        assertThat(sender).isInstanceOf(ConsoleEmailSender.class);
    }

    @Test
    void refusesToStartInProductionWithoutAnApiKey() {
        assertThatThrownBy(() -> create(new BrevoProperties("", "", "ShareWay", BASE_URL), "prod"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BREVO_API_KEY");
        assertThatThrownBy(() -> create(new BrevoProperties(null, null, "ShareWay", BASE_URL)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void requiresASenderWhenTheApiKeyIsSet() {
        assertThatThrownBy(() -> create(new BrevoProperties("xkeysib-test", " ", "ShareWay", BASE_URL), "dev"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BREVO_SENDER_EMAIL");
    }

    private static EmailSender create(BrevoProperties properties, String... profiles) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        return new EmailConfig().emailSender(properties, new VerificationEmailTemplate(), environment);
    }
}
