package com.fundatech.shareway.drivermanagement.interfaces.rest;

import com.fundatech.shareway.drivermanagement.application.AuthenticationService;
import com.fundatech.shareway.drivermanagement.application.LoginResult;
import com.fundatech.shareway.drivermanagement.application.UserRegistrationService;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.ChallengeResponse;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.LoginRequest;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.RegisterUserRequest;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.RegistrationResponse;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.ResendChallengeRequest;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.ResendChallengeResponse;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.TokenResponse;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.VerificationErrorResponse;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.VerifyCodeRequest;
import com.fundatech.shareway.drivermanagement.shared.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registration with email verification, login with optional two-factor "
        + "code by email, and code resends. Codes have 6 digits, are single use and lock after 5 wrong attempts.")
@SecurityRequirements
public class AuthController {

    private final UserRegistrationService userRegistrationService;
    private final AuthenticationService authenticationService;

    public AuthController(UserRegistrationService userRegistrationService, AuthenticationService authenticationService) {
        this.userRegistrationService = userRegistrationService;
        this.authenticationService = authenticationService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a passenger account",
            description = "Creates a PASSENGER account pending email verification and emails a 6-digit code valid for "
                    + "10 minutes. Confirm it with POST /api/v1/auth/email/verify to activate the account and get a token.")
    @ApiResponse(responseCode = "201", description = "Account created, verification code sent")
    @ApiResponse(responseCode = "400", description = "Invalid data",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Email already registered",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "503", description = "The verification email could not be sent; the account was not created",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    public RegistrationResponse register(@Valid @RequestBody RegisterUserRequest request) {
        return RegistrationResponse.from(userRegistrationService.register(request.toCommand()));
    }

    @PostMapping("/login")
    @Operation(summary = "Log in",
            description = "Checks the password. With TWO_FACTOR_ENABLED=true it emails a 6-digit code valid for 5 minutes "
                    + "and answers 202 with the challenge to confirm at POST /api/v1/auth/2fa/verify; with "
                    + "TWO_FACTOR_ENABLED=false it answers 200 with the token. If the email is not verified yet it answers "
                    + "403 EMAIL_NOT_VERIFIED and emails a new verification code, whatever the switch says.")
    @ApiResponse(responseCode = "200", description = "Two-factor login disabled: session token",
            content = @Content(schema = @Schema(implementation = TokenResponse.class)))
    @ApiResponse(responseCode = "202", description = "Password accepted, second-factor code sent",
            content = @Content(schema = @Schema(implementation = ChallengeResponse.class)))
    @ApiResponse(responseCode = "401", description = "Invalid email or password",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "EMAIL_NOT_VERIFIED, with a new EMAIL_VERIFICATION challenge",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    @ApiResponse(responseCode = "503", description = "The code could not be sent",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    public ResponseEntity<Object> login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = authenticationService.login(request.email(), request.password());
        return switch (result) {
            case LoginResult.Authenticated authenticated -> ResponseEntity.ok(TokenResponse.from(authenticated.token()));
            case LoginResult.TwoFactorRequired required ->
                    ResponseEntity.status(HttpStatus.ACCEPTED).body(ChallengeResponse.twoFactor(required.challenge()));
        };
    }

    @PostMapping("/email/verify")
    @Operation(summary = "Confirm the email with the registration code",
            description = "Activates the account and returns a session token.")
    @ApiResponse(responseCode = "200", description = "Email verified",
            content = @Content(schema = @Schema(implementation = TokenResponse.class)))
    @ApiResponse(responseCode = "400", description = "challengeId missing or code without 6 digits (no attempt is used)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "INVALID_CODE, with remainingAttempts",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    @ApiResponse(responseCode = "410", description = "CODE_EXPIRED (resend to get a new one), CHALLENGE_LOCKED or "
            + "CHALLENGE_UNAVAILABLE (log in again to get a new challenge)",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    public TokenResponse verifyEmail(@Valid @RequestBody VerifyCodeRequest request) {
        return TokenResponse.from(authenticationService.verifyEmail(request.challengeId(), request.code()));
    }

    @PostMapping("/2fa/verify")
    @Operation(summary = "Complete a two-factor login", description = "Returns the session token.")
    @ApiResponse(responseCode = "200", description = "Code accepted",
            content = @Content(schema = @Schema(implementation = TokenResponse.class)))
    @ApiResponse(responseCode = "400", description = "challengeId missing or code without 6 digits (no attempt is used)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "INVALID_CODE, with remainingAttempts",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    @ApiResponse(responseCode = "410", description = "CODE_EXPIRED (resend to get a new one), CHALLENGE_LOCKED or "
            + "CHALLENGE_UNAVAILABLE (log in again)",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    public TokenResponse verifyTwoFactor(@Valid @RequestBody VerifyCodeRequest request) {
        return TokenResponse.from(authenticationService.verifyTwoFactor(request.challengeId(), request.code()));
    }

    @PostMapping("/challenges/resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Send a new code for a challenge",
            description = "Invalidates the previous code and restarts its validity. Allowed 60 seconds after the last "
                    + "email and up to 3 times per challenge. Wrong attempts already made still count.")
    @ApiResponse(responseCode = "202", description = "New code sent")
    @ApiResponse(responseCode = "410", description = "CHALLENGE_LOCKED or CHALLENGE_UNAVAILABLE",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    @ApiResponse(responseCode = "429", description = "RESEND_COOLDOWN (with resendAvailableIn and Retry-After) or "
            + "RESEND_LIMIT_REACHED",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    @ApiResponse(responseCode = "503", description = "The code could not be sent",
            content = @Content(schema = @Schema(implementation = VerificationErrorResponse.class)))
    public ResendChallengeResponse resend(@Valid @RequestBody ResendChallengeRequest request) {
        return ResendChallengeResponse.from(authenticationService.resendCode(request.challengeId()));
    }
}
