package com.fundatech.shareway.drivermanagement.bdd;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.fundatech.shareway.drivermanagement.application.EmailDeliveryException;
import com.fundatech.shareway.drivermanagement.application.EmailSender;
import com.fundatech.shareway.drivermanagement.application.VerificationEmail;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Replaces Brevo in the tests: keeps every message so the steps can read the codes, and can simulate an outage.
 */
@Component
@Primary
public class RecordingEmailSender implements EmailSender {

    private final List<VerificationEmail> sent = new CopyOnWriteArrayList<>();
    private volatile boolean failing;

    @Override
    public void send(VerificationEmail email) {
        if (failing) {
            throw new EmailDeliveryException("Simulated email provider outage");
        }
        sent.add(email);
    }

    public void reset() {
        sent.clear();
        failing = false;
    }

    public void failFromNowOn() {
        failing = true;
    }

    public List<VerificationEmail> sentTo(String email) {
        return sent.stream().filter(message -> message.to().equalsIgnoreCase(email)).toList();
    }

    public List<VerificationEmail> sentTo(String email, VerificationPurpose purpose) {
        return sentTo(email).stream().filter(message -> message.purpose() == purpose).toList();
    }

    public String lastCode(String email, VerificationPurpose purpose) {
        List<VerificationEmail> messages = sentTo(email, purpose);
        if (messages.isEmpty()) {
            throw new IllegalStateException("No " + purpose + " email was sent to " + email);
        }
        return messages.getLast().code();
    }

    public String previousCode(String email, VerificationPurpose purpose) {
        List<VerificationEmail> messages = sentTo(email, purpose);
        if (messages.size() < 2) {
            throw new IllegalStateException("Fewer than two " + purpose + " emails were sent to " + email);
        }
        return messages.get(messages.size() - 2).code();
    }
}
