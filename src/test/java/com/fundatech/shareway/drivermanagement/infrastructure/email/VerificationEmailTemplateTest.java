package com.fundatech.shareway.drivermanagement.infrastructure.email;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import com.fundatech.shareway.drivermanagement.application.VerificationEmail;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.infrastructure.email.VerificationEmailTemplate.RenderedEmail;
import org.junit.jupiter.api.Test;

class VerificationEmailTemplateTest {

    private final VerificationEmailTemplate template = new VerificationEmailTemplate();

    @Test
    void emailVerificationTemplateIsInSpanishWithTheCodeAndTheValidity() {
        RenderedEmail email = template.render(new VerificationEmail("ana.torres@upc.edu.pe", "Ana Torres",
                VerificationPurpose.EMAIL_VERIFICATION, "042917", Duration.ofMinutes(10)));

        assertThat(email.subject()).isEqualTo("Confirma tu correo en ShareWay");
        assertThat(email.html())
                .contains("<html lang=\"es\">", "Confirma tu correo", "Hola Ana Torres", "042917", "10 minutos",
                        "Si no fuiste tú", "#0F5F73", "#F2A31B")
                .doesNotContain("{{");
        assertThat(email.text()).contains("Confirma tu correo", "042917", "10 minutos", "Si no fuiste tú")
                .doesNotContain("{{", "<");
    }

    @Test
    void loginTemplateHasItsOwnCopy() {
        RenderedEmail email = template.render(new VerificationEmail("luis.rojas@upc.edu.pe", "Luis Rojas",
                VerificationPurpose.LOGIN_2FA, "123456", Duration.ofMinutes(5)));

        assertThat(email.subject()).isEqualTo("Tu código para iniciar sesión en ShareWay");
        assertThat(email.html()).contains("Tu código para iniciar sesión", "123456", "5 minutos",
                "cambia tu contraseña");
    }

    @Test
    void escapesTheRecipientName() {
        RenderedEmail email = template.render(new VerificationEmail("x@upc.edu.pe", "<script>alert(1)</script>",
                VerificationPurpose.LOGIN_2FA, "123456", Duration.ofMinutes(5)));

        assertThat(email.html()).doesNotContain("<script>").contains("&lt;script&gt;");
    }
}
