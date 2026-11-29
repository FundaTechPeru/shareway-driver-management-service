package com.fundatech.shareway.drivermanagement.interfaces.rest;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.application.UserProfileService;
import com.fundatech.shareway.drivermanagement.application.VehicleService;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.AdminDriverProfileResponse;
import com.fundatech.shareway.drivermanagement.interfaces.rest.dto.VehicleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lookups that the administration panel needs about a driver. Secured to ADMIN in SecurityConfig.
 */
@RestController
@RequestMapping("/api/v1/drivers")
@Tag(name = "Drivers (admin)", description = "Driver lookups for the administration panel")
public class AdminDriverController {

    private final VehicleService vehicleService;
    private final UserProfileService userProfileService;

    public AdminDriverController(VehicleService vehicleService, UserProfileService userProfileService) {
        this.vehicleService = vehicleService;
        this.userProfileService = userProfileService;
    }

    @GetMapping("/{id}/profile")
    @Operation(summary = "Get the full profile of a driver",
            description = "Administrators only. Returns the driver's public fields plus the license "
                    + "number, which is personal data and is not exposed on the public profile (US-07).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The driver's full profile"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid token", content = @io.swagger.v3.oas.annotations.media.Content()),
            @ApiResponse(responseCode = "403", description = "The caller is not an administrator", content = @io.swagger.v3.oas.annotations.media.Content()),
            @ApiResponse(responseCode = "404", description = "The user is unknown or is not a driver", content = @io.swagger.v3.oas.annotations.media.Content())
    })
    public AdminDriverProfileResponse profile(@PathVariable UUID id) {
        return AdminDriverProfileResponse.from(userProfileService.getDriverProfile(id));
    }

    @GetMapping("/{id}/vehicle")
    @Operation(summary = "Get the current vehicle of a driver",
            description = "Administrators only. Returns the driver's current vehicle, or 404 if the "
                    + "driver has none (US-36).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The driver's current vehicle"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid token", content = @io.swagger.v3.oas.annotations.media.Content()),
            @ApiResponse(responseCode = "403", description = "The caller is not an administrator", content = @io.swagger.v3.oas.annotations.media.Content()),
            @ApiResponse(responseCode = "404", description = "The driver has no vehicle", content = @io.swagger.v3.oas.annotations.media.Content())
    })
    public VehicleResponse vehicle(@PathVariable UUID id) {
        return VehicleResponse.from(vehicleService.getCurrentVehicleForDriver(id));
    }
}
