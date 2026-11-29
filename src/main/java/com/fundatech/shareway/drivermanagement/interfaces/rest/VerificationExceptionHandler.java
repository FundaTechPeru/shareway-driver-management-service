package com.fundatech.shareway.drivermanagement.interfaces.rest;

import com.fundatech.shareway.drivermanagement.application.ChallengeUnavailableException;
import com.fundatech.shareway.drivermanagement.application.EmailDeliveryException;
import com.fundatech.shareway.drivermanagement.application.EmailNotVerifiedException;
import com.fundatech.shareway.drivermanagement.application.InvalidVerificationCodeException;
import com.fundatech.shareway.drivermanagement.application.ResendNotAllowedException;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.VerificationErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps the email verification and two-factor errors. Ordered before the global handler, whose catch-all would
 * otherwise turn them into 500. Messages stay generic: they never say whether an email exists.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class VerificationExceptionHandler {

    static final String EMAIL_NOT_VERIFIED = "EMAIL_NOT_VERIFIED";
    static final String INVALID_CODE = "INVALID_CODE";
    static final String EMAIL_DELIVERY_FAILED = "EMAIL_DELIVERY_FAILED";

    @ExceptionHandler(InvalidVerificationCodeException.class)
    public ResponseEntity<VerificationErrorResponse> handleInvalidCode(InvalidVerificationCodeException ex,
                                                                       HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                VerificationErrorResponse.of(HttpStatus.UNAUTHORIZED, INVALID_CODE, ex.getMessage(), request.getRequestURI())
                        .withRemainingAttempts(ex.getRemainingAttempts()));
    }

    @ExceptionHandler(ChallengeUnavailableException.class)
    public ResponseEntity<VerificationErrorResponse> handleUnavailable(ChallengeUnavailableException ex,
                                                                       HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.GONE).body(VerificationErrorResponse.of(HttpStatus.GONE,
                ex.getReason().name(), ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(ResendNotAllowedException.class)
    public ResponseEntity<VerificationErrorResponse> handleResendNotAllowed(ResendNotAllowedException ex,
                                                                            HttpServletRequest request) {
        VerificationErrorResponse body = VerificationErrorResponse.of(HttpStatus.TOO_MANY_REQUESTS,
                ex.getReason().name(), ex.getMessage(), request.getRequestURI());
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
        if (ex.getReason() == ResendNotAllowedException.Reason.RESEND_COOLDOWN) {
            response.header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()));
            body = body.withResendAvailableIn(ex.getRetryAfterSeconds());
        }
        return response.body(body);
    }

    @ExceptionHandler(EmailNotVerifiedException.class)
    public ResponseEntity<VerificationErrorResponse> handleEmailNotVerified(EmailNotVerifiedException ex,
                                                                            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                VerificationErrorResponse.of(HttpStatus.FORBIDDEN, EMAIL_NOT_VERIFIED, ex.getMessage(), request.getRequestURI())
                        .withChallenge(ex.getChallenge()));
    }

    @ExceptionHandler(EmailDeliveryException.class)
    public ResponseEntity<VerificationErrorResponse> handleEmailDelivery(EmailDeliveryException ex,
                                                                         HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(VerificationErrorResponse.of(
                HttpStatus.SERVICE_UNAVAILABLE, EMAIL_DELIVERY_FAILED,
                "We could not send the verification code. Please try again in a few minutes.", request.getRequestURI()));
    }
}
