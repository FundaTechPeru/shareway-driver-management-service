package com.fundatech.shareway.drivermanagement.application;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.EmergencyContact;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import com.fundatech.shareway.drivermanagement.shared.exception.ConflictException;
import com.fundatech.shareway.drivermanagement.shared.exception.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final VerificationChallengeService challengeService;

    public UserRegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                   VerificationChallengeService challengeService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.challengeService = challengeService;
    }

    /**
     * Creates an unverified passenger and emails the verification code. If the email cannot be sent the account
     * is not created, so the user can simply try again.
     */
    @Transactional
    public Registration register(RegisterUserCommand command) {
        String email = User.normalizeEmail(command.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }
        User user = User.registerPassenger(email, passwordEncoder.encode(command.password()),
                command.fullName(), command.phone());
        User saved = userRepository.save(user);
        return new Registration(saved, challengeService.issue(saved, VerificationPurpose.EMAIL_VERIFICATION));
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
