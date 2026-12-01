package com.fundatech.shareway.drivermanagement.interfaces.rest;

import com.fundatech.shareway.drivermanagement.application.AdminAccountDeletionException;
import com.fundatech.shareway.drivermanagement.application.InvalidCurrentPasswordException;
import com.fundatech.shareway.drivermanagement.application.PasswordUnchangedException;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.VerificationErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps the "my account" errors (US-36) to the coded error body the clients already know from the verification
 * flow. The three codes never use 401: a 401 would make the web and the mobile app log the user out, and
 * these errors happen while the session is valid.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccountExceptionHandler {

    static final String INVALID_CURRENT_PASSWORD = "INVALID_CURRENT_PASSWORD";
    static final String PASSWORD_UNCHANGED = "PASSWORD_UNCHANGED";
    static final String ADMIN_ACCOUNT = "ADMIN_ACCOUNT";

    @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ResponseEntity<VerificationErrorResponse> handleInvalidCurrentPassword(
            InvalidCurrentPasswordException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(VerificationErrorResponse.of(
                HttpStatus.UNPROCESSABLE_CONTENT, INVALID_CURRENT_PASSWORD, ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(PasswordUnchangedException.class)
    public ResponseEntity<VerificationErrorResponse> handlePasswordUnchanged(
            PasswordUnchangedException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(VerificationErrorResponse.of(
                HttpStatus.UNPROCESSABLE_CONTENT, PASSWORD_UNCHANGED, ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(AdminAccountDeletionException.class)
    public ResponseEntity<VerificationErrorResponse> handleAdminAccount(
            AdminAccountDeletionException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(VerificationErrorResponse.of(
                HttpStatus.FORBIDDEN, ADMIN_ACCOUNT, ex.getMessage(), request.getRequestURI()));
    }
}
