package com.fundatech.shareway.drivermanagement.interfaces.rest.dto;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.DriverStatus;
import com.fundatech.shareway.drivermanagement.domain.model.User;

/**
 * Driver data for the administration panel: the public fields plus the license number, which is
 * personal data and must not reach a passenger. Served only to administrators (US-07).
 */
public record AdminDriverProfileResponse(
        UUID id,
        String fullName,
        DriverStatus driverStatus,
        String licenseNumber) {

    public static AdminDriverProfileResponse from(User driver) {
        return new AdminDriverProfileResponse(driver.getId(), driver.getFullName(), driver.getDriverStatus(),
                driver.getLicenseNumber());
    }
}
