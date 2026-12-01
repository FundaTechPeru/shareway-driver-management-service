package com.fundatech.shareway.drivermanagement.bdd;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.fundatech.shareway.drivermanagement.application.PasswordChangeNotifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/** Replaces the Brevo notifier in the tests: records every call so the steps can assert them. */
@Component
@Primary
public class RecordingPasswordChangeNotifier implements PasswordChangeNotifier {

    public record Notification(String email, String recipientName) {
    }

    private final List<Notification> sent = new CopyOnWriteArrayList<>();

    @Override
    public void notifyPasswordChanged(String email, String recipientName) {
        sent.add(new Notification(email, recipientName));
    }

    public List<Notification> all() {
        return List.copyOf(sent);
    }

    public List<Notification> sentTo(String email) {
        return sent.stream().filter(notice -> notice.email().equalsIgnoreCase(email)).toList();
    }

    public void reset() {
        sent.clear();
    }
}
