package com.fundatech.shareway.drivermanagement.infrastructure.email;

import com.fundatech.shareway.drivermanagement.application.VerificationEmail;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Spanish HTML and plain-text bodies for the one-time code emails, with the ShareWay style guide colors
 * (primary {@value #PRIMARY}, accent {@value #ACCENT}). Styles are inline because most email clients drop
 * {@code <style>} blocks.
 */
@Component
public class VerificationEmailTemplate {

    static final String PRIMARY = "#0F5F73";
    static final String ACCENT = "#F2A31B";

    public record RenderedEmail(String subject, String html, String text) {
    }

    private record Copy(String subject, String heading, String intro, String ignoreNote) {
    }

    private static final String HTML = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>{{subject}}</title>
            </head>
            <body style="margin:0;padding:0;background-color:#F4F7F8;font-family:Arial,Helvetica,sans-serif;color:#1F2933;">
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background-color:#F4F7F8;padding:24px 0;">
            <tr><td align="center">
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:520px;background-color:#FFFFFF;border-radius:12px;overflow:hidden;">
            <tr><td style="background-color:{{primary}};padding:20px 32px;">
            <span style="font-size:22px;font-weight:bold;color:#FFFFFF;letter-spacing:0.5px;">Share<span style="color:{{accent}};">Way</span></span>
            </td></tr>
            <tr><td style="padding:32px;">
            <h1 style="margin:0 0 16px;font-size:22px;color:{{primary}};">{{heading}}</h1>
            <p style="margin:0 0 8px;font-size:15px;line-height:1.5;">Hola {{name}},</p>
            <p style="margin:0 0 24px;font-size:15px;line-height:1.5;">{{intro}}</p>
            <div style="margin:0 0 24px;padding:18px 0;text-align:center;background-color:#EEF6F8;border:2px solid {{primary}};border-radius:10px;">
            <span style="font-family:'Courier New',Courier,monospace;font-size:36px;font-weight:bold;letter-spacing:10px;color:{{primary}};">{{code}}</span>
            </div>
            <div style="margin:0 0 24px;padding:12px 16px;background-color:#FEF5E6;border-left:4px solid {{accent}};border-radius:6px;font-size:14px;line-height:1.5;">
            Este código vence en <strong>{{minutes}} minutos</strong> y solo se puede usar una vez.
            </div>
            <p style="margin:0 0 8px;font-size:13px;line-height:1.5;color:#52606D;">Nunca compartas este código. ShareWay nunca te lo pedirá por teléfono, chat ni redes sociales.</p>
            <p style="margin:0;font-size:13px;line-height:1.5;color:#52606D;">{{ignoreNote}}</p>
            </td></tr>
            <tr><td style="padding:16px 32px;background-color:#F4F7F8;font-size:12px;color:#7B8794;text-align:center;">
            ShareWay · Viajes compartidos entre universitarios con conductores verificados
            </td></tr>
            </table>
            </td></tr>
            </table>
            </body>
            </html>
            """;

    private static final String TEXT = """
            {{heading}}

            Hola {{name}},

            {{intro}}

            Tu código: {{code}}

            Este código vence en {{minutes}} minutos y solo se puede usar una vez.
            Nunca compartas este código. ShareWay nunca te lo pedirá por teléfono, chat ni redes sociales.
            {{ignoreNote}}

            ShareWay
            """;

    public RenderedEmail render(VerificationEmail email) {
        Copy copy = copyFor(email.purpose());
        String minutes = String.valueOf(email.validity().toMinutes());
        String name = email.recipientName() == null || email.recipientName().isBlank()
                ? "" : email.recipientName().trim();
        String html = HTML
                .replace("{{subject}}", HtmlUtils.htmlEscape(copy.subject()))
                .replace("{{primary}}", PRIMARY)
                .replace("{{accent}}", ACCENT)
                .replace("{{heading}}", copy.heading())
                .replace("{{name}}", HtmlUtils.htmlEscape(name))
                .replace("{{intro}}", copy.intro())
                .replace("{{code}}", HtmlUtils.htmlEscape(email.code()))
                .replace("{{minutes}}", minutes)
                .replace("{{ignoreNote}}", copy.ignoreNote());
        String text = TEXT
                .replace("{{heading}}", copy.heading())
                .replace("{{name}}", name)
                .replace("{{intro}}", copy.intro())
                .replace("{{code}}", email.code())
                .replace("{{minutes}}", minutes)
                .replace("{{ignoreNote}}", copy.ignoreNote());
        return new RenderedEmail(copy.subject(), html, text);
    }

    private static Copy copyFor(VerificationPurpose purpose) {
        return switch (purpose) {
            case EMAIL_VERIFICATION -> new Copy(
                    "Confirma tu correo en ShareWay",
                    "Confirma tu correo",
                    "Gracias por registrarte en ShareWay. Ingresa este código en la aplicación para confirmar tu correo y activar tu cuenta.",
                    "Si no fuiste tú quien creó la cuenta, ignora este correo: sin el código la cuenta no se activa.");
            case LOGIN_2FA -> new Copy(
                    "Tu código para iniciar sesión en ShareWay",
                    "Tu código para iniciar sesión",
                    "Recibimos un inicio de sesión con tu correo y tu contraseña. Ingresa este código para confirmar que eres tú.",
                    "Si no fuiste tú, no ingreses el código y cambia tu contraseña: alguien conoce tu contraseña, pero sin este código no puede entrar.");
        };
    }
}
