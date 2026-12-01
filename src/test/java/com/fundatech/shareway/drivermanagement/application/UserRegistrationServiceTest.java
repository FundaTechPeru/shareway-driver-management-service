package com.fundatech.shareway.drivermanagement.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserRegistrationServiceTest {

    private static final RegisterUserCommand COMMAND = new RegisterUserCommand(
            "ana.torres@upc.edu.pe", "Secret123", "Ana Torres", "+51987654321");

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final VerificationChallengeService challengeService = mock(VerificationChallengeService.class);

    @Test
    void autoVerifyEmailMarksTheAccountVerifiedWithoutIssuingAChallenge() {
        UserRegistrationService service = new UserRegistrationService(
                userRepository, passwordEncoder, challengeService, true);
        when(passwordEncoder.encode("Secret123")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Registration registration = service.register(COMMAND);

        assertThat(registration.user().isEmailVerified()).isTrue();
        assertThat(registration.challenge()).isNull();
        verify(challengeService, never()).issue(any(), any());
    }

    @Test
    void withTheSwitchOffTheAccountIsStillUnverifiedAndAChallengeIsIssued() {
        UserRegistrationService service = new UserRegistrationService(
                userRepository, passwordEncoder, challengeService, false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.register(COMMAND);

        verify(challengeService).issue(any(User.class), any(VerificationPurpose.class));
    }
}
