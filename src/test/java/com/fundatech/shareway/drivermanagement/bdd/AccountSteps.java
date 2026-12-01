package com.fundatech.shareway.drivermanagement.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.User;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Steps for the US-36 "my account" flows: edit, change password and delete. */
public class AccountSteps {

    private static final String ACCOUNT_PATH = "/api/v1/users/me";
    private static final String PASSWORD_PATH = ACCOUNT_PATH + "/password";
    private static final String DELETION_PATH = ACCOUNT_PATH + "/deletion";

    private final ScenarioContext context;
    private final RecordingPasswordChangeNotifier notifier;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountSteps(ScenarioContext context, RecordingPasswordChangeNotifier notifier,
                        UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.context = context;
        this.notifier = notifier;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Before
    public void resetNotifier() {
        notifier.reset();
    }

    @Given("an administrator is registered with email {string} and password {string}")
    public void anAdministratorIsRegistered(String email, String password) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        userRepository.save(User.createAdmin(email, passwordEncoder.encode(password), "Administrator", "+51900000000"));
    }

    @Given("I registered my driver profile with license {string}")
    public void iRegisteredMyDriverProfileWithLicense(String licenseNumber) {
        DriverSteps.registerDriverProfile(context, licenseNumber);
    }

    @Given("I remember my user id as {string}")
    public void iRememberMyUserIdAs(String key) {
        context.getRequest(ACCOUNT_PATH);
        assertThat(context.lastStatus()).as(context.lastBody()).isEqualTo(200);
        context.rememberId(key, UUID.fromString(context.read("$.id")));
    }

    @When("I update my profile with the following data:")
    public void iUpdateMyProfileWithTheFollowingData(Map<String, String> data) {
        context.patchJson(ACCOUNT_PATH, data);
    }

    @When("I update my profile with an empty body")
    public void iUpdateMyProfileWithAnEmptyBody() {
        context.patchJson(ACCOUNT_PATH, Map.of());
    }

    @When("I change my password from {string} to {string}")
    public void iChangeMyPasswordFromTo(String current, String next) {
        context.putJson(PASSWORD_PATH, Map.of("currentPassword", current, "newPassword", next));
    }

    @When("I request to delete my account with password {string}")
    public void iRequestToDeleteMyAccountWithPassword(String password) {
        context.postJson(DELETION_PATH, Map.of("password", password));
    }

    @When("another user {string} with password {string} asks for the public profile of {string}")
    public void anotherUserAsksForThePublicProfileOf(String email, String password, String key) {
        AuthSteps.registerUser(context, email, password);
        AuthSteps.logIn(context, email, password);
        context.getRequest("/api/v1/drivers/" + context.recallId(key) + "/public-profile");
    }

    @Then("I can log in with email {string} and password {string}")
    public void iCanLogInWithEmailAndPassword(String email, String password) {
        context.clearToken();
        context.postJson("/api/v1/auth/login", Map.of("email", email, "password", password));
        assertThat(context.lastStatus()).as(context.lastBody()).isEqualTo(200);
    }

    @Then("I cannot log in with email {string} and password {string}")
    public void iCannotLogInWithEmailAndPassword(String email, String password) {
        context.clearToken();
        context.postJson("/api/v1/auth/login", Map.of("email", email, "password", password));
        assertThat(context.lastStatus()).isEqualTo(401);
    }

    @Then("a password-changed notification was sent to {string}")
    public void aPasswordChangedNotificationWasSentTo(String email) {
        assertThat(notifier.sentTo(email)).as("notifications to %s", email).isNotEmpty();
    }

    @Then("no password-changed notification was sent")
    public void noPasswordChangedNotificationWasSent() {
        assertThat(notifier.all()).isEmpty();
    }
}
