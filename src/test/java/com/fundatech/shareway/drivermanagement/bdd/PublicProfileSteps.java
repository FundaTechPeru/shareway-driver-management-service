package com.fundatech.shareway.drivermanagement.bdd;

import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import io.cucumber.java.en.When;

public class PublicProfileSteps {

    private final ScenarioContext context;
    private final UserRepository userRepository;

    public PublicProfileSteps(ScenarioContext context, UserRepository userRepository) {
        this.context = context;
        this.userRepository = userRepository;
    }

    @When("I view the public profile of the driver {string}")
    public void iViewThePublicProfileOfTheDriver(String email) {
        context.getRequest("/api/v1/drivers/" + driverId(email) + "/public-profile");
    }

    @When("I view the full profile of the driver {string}")
    public void iViewTheFullProfileOfTheDriver(String email) {
        context.getRequest("/api/v1/drivers/" + driverId(email) + "/profile");
    }

    private UUID driverId(String email) {
        return userRepository.findByEmail(User.normalizeEmail(email))
                .orElseThrow(() -> new IllegalStateException("No user registered with email " + email))
                .getId();
    }
}
