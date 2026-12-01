package com.fundatech.shareway.drivermanagement.infrastructure.email;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Spanish HTML and plain-text bodies for the "your ShareWay password changed" notice. It is a security
 * notification sent after a successful password change: no code, no action link (the user already did it),
 * just a heads-up so a stolen-account owner can react. Styles are inline because most email clients drop
 * {@code <style>} blocks.
 */
@Component
public class PasswordChangedEmailTemplate {

    static final String PRIMARY = "#0F5F73";
    static final String ACCENT = "#F2A31B";
    static final String SUBJECT = "Tu contraseña de ShareWay cambió";
    static final String HEADING = "Tu contraseña cambió";
    static final String INTRO = "Te confirmamos que acabas de cambiar la contraseña de tu cuenta de ShareWay.";
    static final String WARNING = "Si no fuiste tú, cambia la contraseña ahora mismo y revisa que nadie más tenga acceso a tu correo.";

    public record RenderedEmail(String subject, String html, String text) {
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
            <div style="margin:0 0 24px;padding:14px 18px;background-color:#FEF5E6;border-left:4px solid {{accent}};border-radius:6px;font-size:14px;line-height:1.5;">
            {{warning}}
            </div>
            <p style="margin:0;font-size:13px;line-height:1.5;color:#52606D;">Este correo es solo un aviso de seguridad; no tienes que responder.</p>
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

            {{warning}}

            Este correo es solo un aviso de seguridad; no tienes que responder.

            ShareWay
            """;

    public RenderedEmail render(String recipientName) {
        String name = recipientName == null || recipientName.isBlank() ? "" : recipientName.trim();
        String html = HTML
                .replace("{{subject}}", HtmlUtils.htmlEscape(SUBJECT))
                .replace("{{primary}}", PRIMARY)
                .replace("{{accent}}", ACCENT)
                .replace("{{heading}}", HEADING)
                .replace("{{name}}", HtmlUtils.htmlEscape(name))
                .replace("{{intro}}", INTRO)
                .replace("{{warning}}", WARNING);
        String text = TEXT
                .replace("{{heading}}", HEADING)
                .replace("{{name}}", name)
                .replace("{{intro}}", INTRO)
                .replace("{{warning}}", WARNING);
        return new RenderedEmail(SUBJECT, html, text);
    }
}
