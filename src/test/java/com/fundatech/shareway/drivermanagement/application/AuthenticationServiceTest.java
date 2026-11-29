package com.fundatech.shareway.drivermanagement.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.Role;
import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.util.ReflectionTestUtils;

class AuthenticationServiceTest {

    private static final String EMAIL = "luis.rojas@upc.edu.pe";
    private static final AccessToken TOKEN = new AccessToken("jwt", 3600);

    private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
    private final AccessTokenProvider tokenProvider = mock(AccessTokenProvider.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final VerificationChallengeService challengeService = mock(VerificationChallengeService.class);
    private boolean twoFactorEnabled;
    private final AuthenticationService service = new AuthenticationService(authenticationManager, tokenProvider,
            userRepository, challengeService, () -> twoFactorEnabled);
    private User user;

    @BeforeEach
    void setUp() {
        user = User.registerPassenger(EMAIL, "hash", "Luis Rojas", "+51987654321");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(tokenProvider.issue(user.getId(), EMAIL, Role.PASSENGER)).thenReturn(TOKEN);
    }

    @Test
    void returnsTheTokenDirectlyWhenTwoFactorIsOff() {
        user.markEmailVerified();
        twoFactorEnabled = false;

        LoginResult result = service.login(EMAIL, "Secret123");

        assertThat(result).isEqualTo(new LoginResult.Authenticated(TOKEN));
        verify(challengeService, never()).issue(any(), any());
    }

    @Test
    void asksForTheSecondFactorWhenTwoFactorIsOn() {
        user.markEmailVerified();
        twoFactorEnabled = true;
        IssuedChallenge challenge = challenge(VerificationPurpose.LOGIN_2FA);
        when(challengeService.issue(user, VerificationPurpose.LOGIN_2FA)).thenReturn(challenge);

        LoginResult result = service.login(EMAIL, "Secret123");

        assertThat(result).isEqualTo(new LoginResult.TwoFactorRequired(challenge));
        verify(tokenProvider, never()).issue(any(), any(), any());
    }

    @Test
    void unverifiedAccountGetsAnEmailVerificationCodeWhateverTheSwitch() {
        for (boolean enabled : new boolean[] {true, false}) {
            twoFactorEnabled = enabled;
            IssuedChallenge challenge = challenge(VerificationPurpose.EMAIL_VERIFICATION);
            when(challengeService.issue(user, VerificationPurpose.EMAIL_VERIFICATION)).thenReturn(challenge);

            assertThatThrownBy(() -> service.login(EMAIL, "Secret123"))
                    .isInstanceOfSatisfying(EmailNotVerifiedException.class,
                            ex -> assertThat(ex.getChallenge()).isEqualTo(challenge));
        }
        verify(challengeService, never()).issue(user, VerificationPurpose.LOGIN_2FA);
    }

    @Test
    void wrongPasswordSendsNothing() {
        twoFactorEnabled = true;
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> service.login(EMAIL, "Wrong1234"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");
        verify(challengeService, never()).issue(any(), any());
    }

    @Test
    void verifyEmailMarksTheAccountAsVerifiedAndIssuesAToken() {
        UUID challengeId = UUID.randomUUID();
        when(challengeService.verify(challengeId, "123456", VerificationPurpose.EMAIL_VERIFICATION)).thenReturn(user);

        AccessToken token = service.verifyEmail(challengeId, "123456");

        assertThat(token).isEqualTo(TOKEN);
        assertThat(user.isEmailVerified()).isTrue();
        verify(userRepository).save(user);
    }

    @Test
    void verifyTwoFactorIssuesAToken() {
        UUID challengeId = UUID.randomUUID();
        when(challengeService.verify(challengeId, "123456", VerificationPurpose.LOGIN_2FA)).thenReturn(user);

        assertThat(service.verifyTwoFactor(challengeId, "123456")).isEqualTo(TOKEN);
    }

    private static IssuedChallenge challenge(VerificationPurpose purpose) {
        return new IssuedChallenge(UUID.randomUUID(), purpose, "l***@upc.edu.pe",
                purpose.validity().toSeconds(), 60);
    }
}
