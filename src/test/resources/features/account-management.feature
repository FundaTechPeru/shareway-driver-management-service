Feature: Manage my account
  As a signed-in user
  I want to edit my profile, change my password and delete my account
  So that I keep control of my information in ShareWay

  Background:
    Given a user is registered with email "leo.cumba@upc.edu.pe" and password "Secret123"
    And I am logged in as "leo.cumba@upc.edu.pe" with password "Secret123"

  # --- PATCH /api/v1/users/me ---

  Scenario: Edit my name and phone
    When I update my profile with the following data:
      | fullName | Leonardo Cumba |
      | phone    | 987654321      |
    Then the response status should be 200
    And the response field "fullName" should be "Leonardo Cumba"
    And the response field "phone" should be "987654321"
    And the response field "email" should be "leo.cumba@upc.edu.pe"

  Scenario: Edit only my phone
    When I update my profile with the following data:
      | phone | +51933222111 |
    Then the response status should be 200
    And the response field "phone" should be "+51933222111"
    And the response field "fullName" should be "Test User"

  Scenario: Reject an update with no fields
    When I update my profile with an empty body
    Then the request should fail with status 400

  Scenario: Reject an invalid phone
    When I update my profile with the following data:
      | phone | 123 |
    Then the request should fail with status 400
    And the response should report errors for fields "phone"

  Scenario: Reject editing the profile without a token
    Given I am not logged in
    When I update my profile with the following data:
      | fullName | X |
    Then the request should fail with status 401

  # --- PUT /api/v1/users/me/password ---

  Scenario: Change my password with the correct current one
    When I change my password from "Secret123" to "Nueva1234"
    Then the response status should be 204
    And a password-changed notification was sent to "leo.cumba@upc.edu.pe"
    And I can log in with email "leo.cumba@upc.edu.pe" and password "Nueva1234"
    And I cannot log in with email "leo.cumba@upc.edu.pe" and password "Secret123"

  Scenario: Reject changing the password with the wrong current one
    When I change my password from "WrongPwd1" to "Nueva1234"
    Then the response status should be 422
    And the response field "code" should be "INVALID_CURRENT_PASSWORD"
    And the response field "status" should be "422"
    And no password-changed notification was sent

  Scenario: Reject changing the password to the same one
    When I change my password from "Secret123" to "Secret123"
    Then the response status should be 422
    And the response field "code" should be "PASSWORD_UNCHANGED"

  Scenario: Reject changing the password to one that fails the rules
    When I change my password from "Secret123" to "short"
    Then the request should fail with status 400
    And the response should report errors for fields "newPassword"

  # --- POST /api/v1/users/me/deletion ---

  Scenario: Delete my account with the correct password
    When I request to delete my account with password "Secret123"
    Then the response status should be 204
    And I cannot log in with email "leo.cumba@upc.edu.pe" and password "Secret123"

  Scenario: My token is refused after I delete the account
    When I request to delete my account with password "Secret123"
    And I request my profile
    Then the request should fail with status 401

  Scenario: My public driver profile answers 404 after deletion
    Given I registered my driver profile with license "Q12345678"
    And I remember my user id as "driverId"
    When I request to delete my account with password "Secret123"
    Then the response status should be 204
    When another user "mia@upc.edu.pe" with password "Secret123" asks for the public profile of "driverId"
    Then the request should fail with status 404

  Scenario: Reject deleting the account with the wrong password
    When I request to delete my account with password "WrongPwd1"
    Then the response status should be 422
    And the response field "code" should be "INVALID_CURRENT_PASSWORD"

  Scenario: Reject deleting an administrator account
    Given an administrator is registered with email "admin@shareway.pe" and password "AdminPwd1"
    And I am logged in as "admin@shareway.pe" with password "AdminPwd1"
    When I request to delete my account with password "AdminPwd1"
    Then the response status should be 403
    And the response field "code" should be "ADMIN_ACCOUNT"

  Scenario: The deleted email can be registered again
    When I request to delete my account with password "Secret123"
    And I register with the following data:
      | email    | leo.cumba@upc.edu.pe |
      | password | Secret123            |
      | fullName | Leo Reborn           |
      | phone    | +51987654321         |
    Then the response status should be 201
