Feature: Email verification at registration
  As a new ShareWay user
  I want to confirm my email with a code sent to it
  So that only people who own the email can activate an account

  Scenario: Registering sends a verification code instead of activating the account
    When I register with the following data:
      | email    | ana.torres@upc.edu.pe |
      | password | Secret123             |
      | fullName | Ana Torres            |
      | phone    | +51987654321          |
    Then the response status should be 201
    And the response field "emailVerificationRequired" should be "true"
    And the response field "emailVerified" should be "false"
    And the response field "expiresIn" should be "600"
    And I should receive a challenge for "EMAIL_VERIFICATION" sent to "a***@upc.edu.pe"
    And 1 "EMAIL_VERIFICATION" email should have been sent to "ana.torres@upc.edu.pe"
    And the code sent to "ana.torres@upc.edu.pe" should have 6 digits
    And the stored challenge should not contain the code sent to "ana.torres@upc.edu.pe"

  Scenario: Confirm the email with the correct code
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    Then I should receive a bearer access token
    When I log in with email "ana.torres@upc.edu.pe" and password "Secret123"
    Then I should receive a bearer access token

  Scenario: The verified state shows in the profile
    Given a user is registered with email "ana.torres@upc.edu.pe" and password "Secret123"
    And I am logged in as "ana.torres@upc.edu.pe" with password "Secret123"
    When I request my profile
    Then the response status should be 200
    And the response field "emailVerified" should be "true"

  Scenario: Reject a wrong code and report the attempts left
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I confirm my email with a wrong code for "ana.torres@upc.edu.pe"
    Then the request should fail with status 401
    And the response field "code" should be "INVALID_CODE"
    And the response should report 4 remaining attempts

  Scenario: Reject an expired code
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And the code has expired
    When I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    Then the request should fail with status 410
    And the response field "code" should be "CODE_EXPIRED"

  Scenario: Lock the challenge after 5 wrong codes
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I confirm my email with a wrong code for "ana.torres@upc.edu.pe" 4 times
    Then the response should report 1 remaining attempts
    When I confirm my email with a wrong code for "ana.torres@upc.edu.pe"
    Then the request should fail with status 401
    And the response should report 0 remaining attempts
    When I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_LOCKED"

  Scenario: A code can be used only once
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    When I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_UNAVAILABLE"

  Scenario: Reject a code that does not have 6 digits without using an attempt
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I confirm my email with the code "12ab"
    Then the request should fail with status 400
    And the response should report errors for fields "code"
    When I confirm my email with a wrong code for "ana.torres@upc.edu.pe"
    Then the response should report 4 remaining attempts

  Scenario: An email verification code is not accepted as a login code
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I submit the email code sent to "ana.torres@upc.edu.pe" to the two-factor endpoint
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_UNAVAILABLE"

  Scenario: Logging in before confirming the email sends a new verification code
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And I remember the current challenge
    When I log in with email "ana.torres@upc.edu.pe" and password "Secret123"
    Then the request should fail with status 403
    And the response field "code" should be "EMAIL_NOT_VERIFIED"
    And I should receive a challenge for "EMAIL_VERIFICATION" sent to "a***@upc.edu.pe"
    And 2 "EMAIL_VERIFICATION" emails should have been sent to "ana.torres@upc.edu.pe"
    When I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    Then I should receive a bearer access token

  Scenario: The new verification code replaces the one sent at registration
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And I remember the current challenge
    And I log in with email "ana.torres@upc.edu.pe" and password "Secret123"
    When I confirm my email for the remembered challenge with the code sent to "ana.torres@upc.edu.pe"
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_UNAVAILABLE"

  Scenario: Logging in to an unverified account with a wrong password sends nothing
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I log in with email "ana.torres@upc.edu.pe" and password "Wrong1234"
    Then the request should fail with status 401
    And 1 "EMAIL_VERIFICATION" email should have been sent to "ana.torres@upc.edu.pe"

  Scenario: Email verification is required even when two-factor login is disabled
    Given two-factor login is disabled
    And "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I log in with email "ana.torres@upc.edu.pe" and password "Secret123"
    Then the request should fail with status 403
    And the response field "code" should be "EMAIL_NOT_VERIFIED"

  Scenario: Accounts created before email verification existed are treated as verified
    Given an account "old.user@upc.edu.pe" with password "Secret123" created before email verification existed
    When I log in with email "old.user@upc.edu.pe" and password "Secret123"
    Then I should receive a bearer access token
    And no email should have been sent to "old.user@upc.edu.pe"

  Scenario: Do not create the account when the verification email cannot be sent
    Given the email service is down
    When I register with the following data:
      | email    | ana.torres@upc.edu.pe |
      | password | Secret123             |
      | fullName | Ana Torres            |
      | phone    | +51987654321          |
    Then the request should fail with status 503
    And the response field "code" should be "EMAIL_DELIVERY_FAILED"
    And no account should exist for "ana.torres@upc.edu.pe"

  Scenario: Reject a resend before the cooldown
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I request a new code
    Then the request should fail with status 429
    And the response field "code" should be "RESEND_COOLDOWN"
    And the response header "Retry-After" should be present
    And 1 "EMAIL_VERIFICATION" email should have been sent to "ana.torres@upc.edu.pe"

  Scenario: Resend after the cooldown replaces the previous code
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And the resend cooldown has passed
    When I request a new code
    Then the response status should be 202
    And the response field "expiresIn" should be "600"
    And the response field "resendAvailableIn" should be "60"
    And the response field "remainingResends" should be "2"
    And 2 "EMAIL_VERIFICATION" emails should have been sent to "ana.torres@upc.edu.pe"
    When I confirm my email with the previous code sent to "ana.torres@upc.edu.pe"
    Then the request should fail with status 401
    When I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    Then I should receive a bearer access token

  Scenario: Resend gives a fresh code after the previous one expired
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And the code has expired
    And the resend cooldown has passed
    When I request a new code
    Then the response status should be 202
    When I confirm my email with the code sent to "ana.torres@upc.edu.pe"
    Then I should receive a bearer access token

  Scenario: Allow at most 3 resends per challenge
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And I request a new code 3 times waiting for the cooldown
    And the resend cooldown has passed
    When I request a new code
    Then the request should fail with status 429
    And the response field "code" should be "RESEND_LIMIT_REACHED"
    And 4 "EMAIL_VERIFICATION" emails should have been sent to "ana.torres@upc.edu.pe"

  Scenario: Reject a resend for an unknown challenge
    When I request a new code for an unknown challenge
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_UNAVAILABLE"

  Scenario: Reject a resend for a locked challenge
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    And I confirm my email with a wrong code for "ana.torres@upc.edu.pe" 5 times
    And the resend cooldown has passed
    When I request a new code
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_LOCKED"
