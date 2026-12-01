package com.fundatech.shareway.drivermanagement.application;

import java.time.Instant;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.Role;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.repository.DriverAvailabilityRepository;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import com.fundatech.shareway.drivermanagement.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * "My account" actions for the authenticated user (US-36): edit contact data, change the password and
 * delete the account. The controller gets the id from the validated bearer token, so these methods never
 * need to authorize the caller.
 */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DriverAvailabilityRepository availabilityRepository;
    private final PasswordChangeNotifier passwordChangeNotifier;

    public AccountService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                          DriverAvailabilityRepository availabilityRepository,
                          PasswordChangeNotifier passwordChangeNotifier) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.availabilityRepository = availabilityRepository;
        this.passwordChangeNotifier = passwordChangeNotifier;
    }

    /** Replaces the contact data with whatever fields the command carries. */
    @Transactional
    public User updateProfile(UUID userId, UpdateProfileCommand command) {
        User user = loadActive(userId);
        user.updateContact(command.fullName(), command.phone());
        return userRepository.save(user);
    }

    /**
     * Replaces the password after verifying the current one. The security notification email is sent after
     * the row is saved and never fails the change: Brevo being down must not lock a user out of their own
     * action. The new password must not equal the current one.
     */
    @Transactional
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = loadActive(userId);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new PasswordUnchangedException();
        }
        user.changePassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        notifyPasswordChanged(user);
    }

    /**
     * Anonymizes the account after verifying the password. Admin accounts are refused. Documents and
     * vehicles stay linked to the (now anonymous) id for auditing, but the weekly availability slots are
     * removed because they would still offer a ride on the driver's schedule.
     */
    @Transactional
    public void deleteAccount(UUID userId, String password) {
        User user = loadActive(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new AdminAccountDeletionException();
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        if (user.isDriver()) {
            availabilityRepository.deleteAllByDriverId(user.getId());
        }
        String anonymizedEmail = "deleted+" + user.getId() + "@shareway.invalid";
        String randomHash = passwordEncoder.encode(UUID.randomUUID().toString());
        user.delete(anonymizedEmail, randomHash, Instant.now());
        userRepository.save(user);
    }

    private User loadActive(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.isDeleted()) {
            // The authentication filter already refuses tokens of deleted accounts, so we only get here in
            // the window between the delete and the next request: treat the row as if it no longer existed.
            throw new ResourceNotFoundException("User not found");
        }
        return user;
    }

    private void notifyPasswordChanged(User user) {
        try {
            passwordChangeNotifier.notifyPasswordChanged(user.getEmail(), user.getFullName());
        } catch (RuntimeException ex) {
            log.warn("Could not notify {} that their password changed: {}", user.getEmail(), ex.getMessage());
        }
    }
}
