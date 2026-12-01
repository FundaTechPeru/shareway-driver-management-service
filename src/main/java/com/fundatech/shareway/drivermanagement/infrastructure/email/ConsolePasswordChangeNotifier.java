package com.fundatech.shareway.drivermanagement.infrastructure.email;

import com.fundatech.shareway.drivermanagement.application.PasswordChangeNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development replacement for Brevo: logs a line instead of emailing. Only used when BREVO_API_KEY is empty
 * on the dev, test or local profiles (see {@link EmailConfig}).
 */
public class ConsolePasswordChangeNotifier implements PasswordChangeNotifier {

    private static final Logger log = LoggerFactory.getLogger(ConsolePasswordChangeNotifier.class);

    @Override
    public void notifyPasswordChanged(String email, String recipientName) {
        log.warn("[DEV ONLY] password changed notification to {} (set BREVO_API_KEY to send real emails)", email);
    }
}
