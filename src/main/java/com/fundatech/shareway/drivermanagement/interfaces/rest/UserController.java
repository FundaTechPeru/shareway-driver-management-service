package com.fundatech.shareway.drivermanagement.interfaces.rest;

import com.fundatech.shareway.drivermanagement.application.AccountService;
import com.fundatech.shareway.drivermanagement.application.UserProfileService;
import com.fundatech.shareway.drivermanagement.application.UserRegistrationService;
import com.fundatech.shareway.drivermanagement.infrastructure.security.AuthenticatedUser;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.ChangePasswordRequest;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.DeleteAccountRequest;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.DriverProfileResponse;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.RegisterDriverProfileRequest;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.UpdateProfileRequest;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@Tag(name = "Users", description = "Profile and driver profile of the authenticated user")
public class UserController {

    private final UserProfileService userProfileService;
    private final UserRegistrationService userRegistrationService;
    private final AccountService accountService;

    public UserController(UserProfileService userProfileService, UserRegistrationService userRegistrationService,
                          AccountService accountService) {
        this.userProfileService = userProfileService;
        this.userRegistrationService = userRegistrationService;
        this.accountService = accountService;
    }

    @GetMapping
    @Operation(summary = "Get my profile")
    public UserResponse me(@Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser principal) {
        return UserResponse.from(userProfileService.getProfile(principal.id()));
    }

    @PatchMapping
    @Operation(summary = "Edit my profile",
            description = "Changes the full name and/or phone of the authenticated user. Both fields are "
                    + "optional; at least one must be present. The email is not editable here.")
    public UserResponse updateProfile(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        return UserResponse.from(accountService.updateProfile(principal.id(), request.toCommand()));
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change my password",
            description = "Returns 422 INVALID_CURRENT_PASSWORD if the current password is wrong, and "
                    + "422 PASSWORD_UNCHANGED if the new password is equal to the current one. A security "
                    + "notification email is sent; a failed send is logged and does not fail the change.")
    public void changePassword(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        accountService.changePassword(principal.id(), request.currentPassword(), request.newPassword());
    }

    @PostMapping("/deletion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete my account",
            description = "Anonymizes the account after verifying the password. Returns 422 "
                    + "INVALID_CURRENT_PASSWORD if the password is wrong, and 403 ADMIN_ACCOUNT for admin "
                    + "accounts (they are managed by another administrator, not from this endpoint). "
                    + "POST is used on a subresource because some proxies drop the body of a DELETE.")
    public void deleteAccount(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody DeleteAccountRequest request) {
        accountService.deleteAccount(principal.id(), request.password());
    }

    @PostMapping("/driver-profile")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register as a driver",
            description = "Changes the role to DRIVER with status PENDING_VERIFICATION. "
                    + "Returns 409 if already a driver or the license number is taken.")
    public DriverProfileResponse registerDriverProfile(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody RegisterDriverProfileRequest request) {
        return DriverProfileResponse.from(userRegistrationService.registerDriver(principal.id(), request.toCommand()));
    }

    @GetMapping("/driver-profile")
    @Operation(summary = "Get my driver profile", description = "Returns 404 if the user is not a driver.")
    public DriverProfileResponse driverProfile(@Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser principal) {
        return DriverProfileResponse.from(userProfileService.getDriverProfile(principal.id()));
    }
}
