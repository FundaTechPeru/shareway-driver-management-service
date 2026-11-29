package com.fundatech.shareway.drivermanagement.application;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login in up to two steps. A correct password returns the token directly when two-factor login is disabled,
 * or a LOGIN_2FA challenge when it is enabled. An account whose email is not verified gets a new
 * EMAIL_VERIFICATION code instead, whatever the switch says.
 */
@Service
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final AccessTokenProvider accessTokenProvider;
    private final UserRepository userRepository;
    private final VerificationChallengeService challengeService;
    private final TwoFactorPolicy twoFactorPolicy;

    public AuthenticationService(AuthenticationManager authenticationManager, AccessTokenProvider accessTokenProvider,
                                 UserRepository userRepository, VerificationChallengeService challengeService,
                                 TwoFactorPolicy twoFactorPolicy) {
        this.authenticationManager = authenticationManager;
        this.accessTokenProvider = accessTokenProvider;
        this.userRepository = userRepository;
        this.challengeService = challengeService;
        this.twoFactorPolicy = twoFactorPolicy;
    }

    /**
     * @throws BadCredentialsException   when the email or password is wrong
     * @throws EmailNotVerifiedException when the password is right but the email is not verified (a code is sent)
     */
    @Transactional(noRollbackFor = EmailNotVerifiedException.class)
    public LoginResult login(String email, String password) {
        String normalizedEmail = User.normalizeEmail(email);
        try {
            authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(normalizedEmail, password));
        } catch (AuthenticationException ex) {
            throw new BadCredentialsException("Invalid email or password");
        }
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException(challengeService.issue(user, VerificationPurpose.EMAIL_VERIFICATION));
        }
        if (twoFactorPolicy.isEnabled()) {
            return new LoginResult.TwoFactorRequired(challengeService.issue(user, VerificationPurpose.LOGIN_2FA));
        }
        return new LoginResult.Authenticated(issueToken(user));
    }

    /** Confirms the email with the registration code and starts a session. */
    @Transactional(noRollbackFor = InvalidVerificationCodeException.class)
    public AccessToken verifyEmail(UUID challengeId, String code) {
        User user = challengeService.verify(challengeId, code, VerificationPurpose.EMAIL_VERIFICATION);
        user.markEmailVerified();
        userRepository.save(user);
        return issueToken(user);
    }

    /** Completes a two-factor login. */
    @Transactional(noRollbackFor = InvalidVerificationCodeException.class)
    public AccessToken verifyTwoFactor(UUID challengeId, String code) {
        return issueToken(challengeService.verify(challengeId, code, VerificationPurpose.LOGIN_2FA));
    }

    @Transactional
    public ResentChallenge resendCode(UUID challengeId) {
        return challengeService.resend(challengeId);
    }

    private AccessToken issueToken(User user) {
        return accessTokenProvider.issue(user.getId(), user.getEmail(), user.getRole());
    }
}
