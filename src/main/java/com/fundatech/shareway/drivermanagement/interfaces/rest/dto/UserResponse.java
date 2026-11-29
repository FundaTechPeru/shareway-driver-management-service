package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import java.time.Instant;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.DriverStatus;
import com.fundatech.shareway.drivermanagement.domain.model.Role;
import com.fundatech.shareway.drivermanagement.domain.model.User;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        Role role,
        DriverStatus driverStatus,
        boolean emailVerified,
        Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                user.getRole(), user.getDriverStatus(), user.isEmailVerified(), user.getCreatedAt());
    }
}
