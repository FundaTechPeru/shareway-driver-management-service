Feature: Two-factor login by email
  As a ShareWay user
  I want every login to be confirmed with a code sent to my email
  So that a stolen password is not enough to enter my account

  Background:
    Given two-factor login is enabled
    And a user is registered with email "luis.rojas@upc.edu.pe" and password "Secret123"

  Scenario: A correct password asks for the emailed code
    When I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    Then the response status should be 202
    And the response field "twoFactorRequired" should be "true"
    And the response field "expiresIn" should be "300"
    And the response should not contain the field "accessToken"
    And I should receive a challenge for "LOGIN_2FA" sent to "l***@upc.edu.pe"
    And 1 "LOGIN_2FA" email should have been sent to "luis.rojas@upc.edu.pe"

  Scenario: Complete the login with the correct code
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    When I confirm the login with the code sent to "luis.rojas@upc.edu.pe"
    Then I should receive a bearer access token

  Scenario: Use the issued token after the second factor
    Given I am logged in as "luis.rojas@upc.edu.pe" with password "Secret123"
    When I request my profile
    Then the response status should be 200
    And the response field "email" should be "luis.rojas@upc.edu.pe"

  Scenario: A wrong password sends no code
    When I log in with email "luis.rojas@upc.edu.pe" and password "Wrong1234"
    Then the request should fail with status 401
    And 0 "LOGIN_2FA" emails should have been sent to "luis.rojas@upc.edu.pe"

  Scenario: Reject a wrong code and report the attempts left
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    When I confirm the login with a wrong code for "luis.rojas@upc.edu.pe"
    Then the request should fail with status 401
    And the response field "code" should be "INVALID_CODE"
    And the response should report 4 remaining attempts

  Scenario: Reject an expired code
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    And the code has expired
    When I confirm the login with the code sent to "luis.rojas@upc.edu.pe"
    Then the request should fail with status 410
    And the response field "code" should be "CODE_EXPIRED"

  Scenario: Lock the login after 5 wrong codes
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    When I confirm the login with a wrong code for "luis.rojas@upc.edu.pe" 5 times
    Then the request should fail with status 401
    And the response should report 0 remaining attempts
    When I confirm the login with the code sent to "luis.rojas@upc.edu.pe"
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_LOCKED"

  Scenario: A login code can be used only once
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    And I confirm the login with the code sent to "luis.rojas@upc.edu.pe"
    When I confirm the login with the code sent to "luis.rojas@upc.edu.pe"
    Then the request should fail with status 410
    And the response field "code" should be "CHALLENGE_UNAVAILABLE"

  Scenario: A login code is not accepted to verify an email
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    When I confirm my email with the code sent to "luis.rojas@upc.edu.pe"
    Then the request should fail with status 410

  Scenario: A new login replaces the previous login code
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    And I remember the current challenge
    And I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    When I confirm the login for the remembered challenge with the code sent to "luis.rojas@upc.edu.pe"
    Then the request should fail with status 410
    When I confirm the login with the code sent to "luis.rojas@upc.edu.pe"
    Then I should receive a bearer access token

  Scenario: Reject a resend before the cooldown
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    When I request a new code
    Then the request should fail with status 429
    And the response field "code" should be "RESEND_COOLDOWN"
    And the response header "Retry-After" should be present

  Scenario: Resend after the cooldown replaces the previous login code
    Given I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    And the resend cooldown has passed
    When I request a new code
    Then the response status should be 202
    And the response field "expiresIn" should be "300"
    When I confirm the login with the previous code sent to "luis.rojas@upc.edu.pe"
    Then the request should fail with status 401
    When I confirm the login with the code sent to "luis.rojas@upc.edu.pe"
    Then I should receive a bearer access token

  Scenario: An unverified account gets the email verification code instead
    Given "ana.torres@upc.edu.pe" registered with password "Secret123" but did not confirm the email
    When I log in with email "ana.torres@upc.edu.pe" and password "Secret123"
    Then the request should fail with status 403
    And the response field "code" should be "EMAIL_NOT_VERIFIED"
    And 0 "LOGIN_2FA" emails should have been sent to "ana.torres@upc.edu.pe"

  Scenario: Accounts created before email verification existed also get the second factor
    Given an account "old.user@upc.edu.pe" with password "Secret123" created before email verification existed
    When I log in with email "old.user@upc.edu.pe" and password "Secret123"
    Then the response status should be 202
    When I confirm the login with the code sent to "old.user@upc.edu.pe"
    Then I should receive a bearer access token

  Scenario: Return the token directly when two-factor login is switched off
    Given two-factor login is disabled
    When I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    Then I should receive a bearer access token
    And 0 "LOGIN_2FA" emails should have been sent to "luis.rojas@upc.edu.pe"

  Scenario: Report a failure when the login code cannot be sent
    Given the email service is down
    When I log in with email "luis.rojas@upc.edu.pe" and password "Secret123"
    Then the request should fail with status 503
    And the response field "code" should be "EMAIL_DELIVERY_FAILED"
