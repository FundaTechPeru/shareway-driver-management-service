package com.fundatech.shareway.drivermanagement.application;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.EmergencyContact;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import com.fundatech.shareway.drivermanagement.shared.exception.ConflictException;
import com.fundatech.shareway.drivermanagement.shared.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final VerificationChallengeService challengeService;
    private final boolean autoVerifyEmail;

    public UserRegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                   VerificationChallengeService challengeService,
                                   @Value("${app.auth.auto-verify-email:false}") boolean autoVerifyEmail) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.challengeService = challengeService;
        this.autoVerifyEmail = autoVerifyEmail;
    }

    /**
     * Creates an unverified passenger and emails the verification code. If the email cannot be sent the account
     * is not created, so the user can simply try again. When {@code app.auth.auto-verify-email=true} the account
     * is created already verified and no code is sent, so the returned {@link Registration#challenge()} is
     * {@code null}; this is a seeding switch, not a normal path, and must stay off in production.
     */
    @Transactional
    public Registration register(RegisterUserCommand command) {
        String email = User.normalizeEmail(command.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }
        User user = User.registerPassenger(email, passwordEncoder.encode(command.password()),
                command.fullName(), command.phone());
        if (autoVerifyEmail) {
            user.markEmailVerified();
        }
        User saved = userRepository.save(user);
        IssuedChallenge challenge = autoVerifyEmail
                ? null
                : challengeService.issue(saved, VerificationPurpose.EMAIL_VERIFICATION);
        return new Registration(saved, challenge);
    }

    @Transactional
    public User registerDriver(UUID userId, RegisterDriverCommand command) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.isDriver()) {
            throw new ConflictException("User is already registered as a driver");
        }
        if (userRepository.existsByLicenseNumber(command.licenseNumber())) {
            throw new ConflictException("License number is already registered");
        }
        user.registerAsDriver(command.licenseNumber(), new EmergencyContact(
                command.emergencyContactName(),
                command.emergencyContactPhone(),
                command.emergencyContactRelationship()));
        return userRepository.save(user);
    }
}
