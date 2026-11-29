package com.fundatech.shareway.drivermanagement.infrastructure.email;

import com.fundatech.shareway.drivermanagement.application.EmailSender;
import com.fundatech.shareway.drivermanagement.application.VerificationEmail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development replacement for Brevo: prints the code to the console instead of emailing it. It is only created
 * under the dev, test or local profiles when BREVO_API_KEY is empty (see {@link EmailConfig}), so codes never reach
 * production logs.
 */
public class ConsoleEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleEmailSender.class);

    @Override
    public void send(VerificationEmail email) {
        log.warn("[DEV ONLY] {} code for {}: {} (valid for {} minutes; set BREVO_API_KEY to send real emails)",
                email.purpose(), email.to(), email.code(), email.validity().toMinutes());
    }
}
