package com.fundatech.shareway.drivermanagement.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.fundatech.shareway.drivermanagement.domain.model.VerificationPurpose;
import com.fundatech.shareway.drivermanagement.domain.repository.UserRepository;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

public class VerificationSteps {

    private static final String EMAIL_VERIFY_PATH = "/api/v1/auth/email/verify";
    private static final String TWO_FACTOR_VERIFY_PATH = "/api/v1/auth/2fa/verify";
    private static final String RESEND_PATH = "/api/v1/auth/challenges/resend";

    private final ScenarioContext context;
    private final RecordingEmailSender emails;
    private final SwitchableTwoFactorPolicy twoFactorPolicy;
    private final JdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private UUID firstChallengeId;

    public VerificationSteps(ScenarioContext context, RecordingEmailSender emails,
                             SwitchableTwoFactorPolicy twoFactorPolicy, JdbcTemplate jdbcTemplate,
                             UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.context = context;
        this.emails = emails;
        this.twoFactorPolicy = twoFactorPolicy;
        this.jdbcTemplate = jdbcTemplate;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Before
    public void resetVerificationDoubles() {
        emails.reset();
        twoFactorPolicy.set(false);
    }

    @Given("two-factor login is enabled")
    public void twoFactorLoginIsEnabled() {
        twoFactorPolicy.set(true);
    }

    @Given("two-factor login is disabled")
    public void twoFactorLoginIsDisabled() {
        twoFactorPolicy.set(false);
    }

    @Given("the email service is down")
    public void theEmailServiceIsDown() {
        emails.failFromNowOn();
    }

    @Given("{string} registered with password {string} but did not confirm the email")
    public void registeredWithoutConfirming(String email, String password) {
        AuthSteps.registerUnverifiedUser(context, email, password);
    }

    @Given("an account {string} with password {string} created before email verification existed")
    public void anAccountCreatedBeforeEmailVerificationExisted(String email, String password) {
        // Insert the row the way the old schema did, without the email_verified column, so the column default applies.
        jdbcTemplate.update("INSERT INTO users (id, email, password_hash, full_name, phone, role, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), email, passwordEncoder.encode(password), "Legacy User", "+51987654321",
                "PASSENGER", Timestamp.from(Instant.now()));
    }

    @Given("I remember the current challenge")
    public void iRememberTheCurrentChallenge() {
        firstChallengeId = context.currentChallengeId();
    }

    @Given("the code has expired")
    public void theCodeHasExpired() {
        jdbcTemplate.update("UPDATE verification_challenges SET expires_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minusSeconds(1)), context.currentChallengeId());
    }

    @Given("the resend cooldown has passed")
    public void theResendCooldownHasPassed() {
        jdbcTemplate.update("UPDATE verification_challenges SET last_sent_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minusSeconds(61)), context.currentChallengeId());
    }

    @When("I confirm my email with the code sent to {string}")
    public void iConfirmMyEmailWithTheCodeSentTo(String email) {
        submit(EMAIL_VERIFY_PATH, emails.lastCode(email, VerificationPurpose.EMAIL_VERIFICATION));
    }

    @When("I confirm my email with the previous code sent to {string}")
    public void iConfirmMyEmailWithThePreviousCodeSentTo(String email) {
        submit(EMAIL_VERIFY_PATH, emails.previousCode(email, VerificationPurpose.EMAIL_VERIFICATION));
    }

    @When("I confirm my email with a wrong code for {string}")
    public void iConfirmMyEmailWithAWrongCode(String email) {
        submit(EMAIL_VERIFY_PATH, wrongCode(emails.lastCode(email, VerificationPurpose.EMAIL_VERIFICATION)));
    }

    @When("I confirm my email with a wrong code for {string} {int} times")
    public void iConfirmMyEmailWithAWrongCodeTimes(String email, int times) {
        for (int i = 0; i < times; i++) {
            iConfirmMyEmailWithAWrongCode(email);
        }
    }

    @When("I confirm my email with the code {string}")
    public void iConfirmMyEmailWithTheCode(String code) {
        submit(EMAIL_VERIFY_PATH, code);
    }

    @When("I confirm my email for the remembered challenge with the code sent to {string}")
    public void iConfirmMyEmailForTheRememberedChallenge(String email) {
        submitForRememberedChallenge(EMAIL_VERIFY_PATH, emails.previousCode(email, VerificationPurpose.EMAIL_VERIFICATION));
    }

    @When("I confirm the login with the code sent to {string}")
    public void iConfirmTheLoginWithTheCodeSentTo(String email) {
        submit(TWO_FACTOR_VERIFY_PATH, emails.lastCode(email, VerificationPurpose.LOGIN_2FA));
    }

    @When("I confirm the login with the previous code sent to {string}")
    public void iConfirmTheLoginWithThePreviousCodeSentTo(String email) {
        submit(TWO_FACTOR_VERIFY_PATH, emails.previousCode(email, VerificationPurpose.LOGIN_2FA));
    }

    @When("I confirm the login with a wrong code for {string}")
    public void iConfirmTheLoginWithAWrongCode(String email) {
        submit(TWO_FACTOR_VERIFY_PATH, wrongCode(emails.lastCode(email, VerificationPurpose.LOGIN_2FA)));
    }

    @When("I confirm the login with a wrong code for {string} {int} times")
    public void iConfirmTheLoginWithAWrongCodeTimes(String email, int times) {
        for (int i = 0; i < times; i++) {
            iConfirmTheLoginWithAWrongCode(email);
        }
    }

    @When("I confirm the login for the remembered challenge with the code sent to {string}")
    public void iConfirmTheLoginForTheRememberedChallenge(String email) {
        submitForRememberedChallenge(TWO_FACTOR_VERIFY_PATH, emails.previousCode(email, VerificationPurpose.LOGIN_2FA));
    }

    @When("I submit the email code sent to {string} to the two-factor endpoint")
    public void iSubmitTheEmailCodeToTheTwoFactorEndpoint(String email) {
        submit(TWO_FACTOR_VERIFY_PATH, emails.lastCode(email, VerificationPurpose.EMAIL_VERIFICATION));
    }

    @When("I request a new code")
    public void iRequestANewCode() {
        context.postJson(RESEND_PATH, Map.of("challengeId", context.currentChallengeId().toString()));
    }

    @When("I request a new code {int} times waiting for the cooldown")
    public void iRequestANewCodeTimesWaitingForTheCooldown(int times) {
        for (int i = 0; i < times; i++) {
            theResendCooldownHasPassed();
            iRequestANewCode();
            assertThat(context.lastStatus()).as(context.lastBody()).isEqualTo(202);
        }
    }

    @When("I request a new code for an unknown challenge")
    public void iRequestANewCodeForAnUnknownChallenge() {
        context.postJson(RESEND_PATH, Map.of("challengeId", UUID.randomUUID().toString()));
    }

    @Then("I should receive a challenge for {string} sent to {string}")
    public void iShouldReceiveAChallenge(String purpose, String maskedEmail) {
        assertThat((String) context.read("$.purpose")).isEqualTo(purpose);
        assertThat((String) context.read("$.challengeId")).isNotBlank();
        assertThat((String) context.read("$.maskedEmail")).isEqualTo(maskedEmail);
        assertThat((Integer) context.read("$.resendAvailableIn")).isEqualTo(60);
    }

    @Then("{int} {string} email(s) should have been sent to {string}")
    public void emailsShouldHaveBeenSentTo(int count, String purpose, String email) {
        assertThat(emails.sentTo(email, VerificationPurpose.valueOf(purpose))).hasSize(count);
    }

    @Then("no email should have been sent to {string}")
    public void noEmailShouldHaveBeenSentTo(String email) {
        assertThat(emails.sentTo(email)).isEmpty();
    }

    @Then("the code sent to {string} should have 6 digits")
    public void theCodeSentToShouldHave6Digits(String email) {
        assertThat(emails.sentTo(email)).isNotEmpty();
        assertThat(emails.sentTo(email).getLast().code()).matches("\\d{6}");
    }

    @Then("the response should report {int} remaining attempts")
    public void theResponseShouldReportRemainingAttempts(int remaining) {
        assertThat((Integer) context.read("$.remainingAttempts")).isEqualTo(remaining);
    }

    @Then("the response header {string} should be present")
    public void theResponseHeaderShouldBePresent(String header) {
        assertThat(context.lastHeader(header)).isNotBlank();
    }

    @Then("no account should exist for {string}")
    public void noAccountShouldExistFor(String email) {
        assertThat(userRepository.existsByEmail(email)).isFalse();
    }

    @Then("the stored challenge should not contain the code sent to {string}")
    public void theStoredChallengeShouldNotContainTheCode(String email) {
        String code = emails.sentTo(email).getLast().code();
        String hash = jdbcTemplate.queryForObject("SELECT code_hash FROM verification_challenges WHERE id = ?",
                String.class, context.currentChallengeId());
        assertThat(hash).hasSize(64).doesNotContain(code);
    }

    private void submit(String path, String code) {
        context.postJson(path, Map.of("challengeId", context.currentChallengeId().toString(), "code", code));
    }

    /** Answers the remembered (older) challenge, then goes back to the latest one. */
    private void submitForRememberedChallenge(String path, String code) {
        UUID latest = context.currentChallengeId();
        context.useChallenge(firstChallengeId);
        submit(path, code);
        context.useChallenge(latest);
    }

    private static String wrongCode(String code) {
        return "%06d".formatted((Integer.parseInt(code) + 1) % 1_000_000);
    }
}
