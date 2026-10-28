@create-account
Feature: Create an account with email and OTP
  Sign-in options → Continue with Email → "Create an Account" → form → 6-digit OTP from email → onboarding
  ("Device & Recording" chosen, setup steps skipped, the device is never paired) → Home.
  "<new temporary email>" makes a fresh mail.tm inbox for the run, and the OTP is read from it.
  "<test account email>" is the existing account from credentials.properties.
  At the end the app is logged back in as the test account.

  Background:
    Given I am logged out and on the Create an Account form

  Scenario: Create a new account with the emailed OTP
    When I fill the form with name "Auto Signup", email "<new temporary email>", password "Auto@12345" and confirm password "Auto@12345"
    And I agree to the Terms and Privacy Policy
    And I tap Sign Up
    Then the OTP Verification screen opens
    When I enter the 6-digit code from the verification email
    And I go through the onboarding choosing Device & Recording and skip the setup steps
    Then I land on Home and My Profile shows the new name and email

  Scenario: An email that already has an account is rejected
    When I fill the form with name "Auto Signup", email "<test account email>", password "Auto@12345" and confirm password "Auto@12345"
    And I agree to the Terms and Privacy Policy
    And I tap Sign Up
    Then I see the sign-up error "User already exists with this email"
    And I stay on the Create an Account form

  Scenario: Passwords that do not match are rejected
    When I fill the form with name "Auto Signup", email "mismatch.check@example.com", password "Auto@12345" and confirm password "Other@99999"
    And I agree to the Terms and Privacy Policy
    And I tap Sign Up
    Then I see the sign-up error "Passwords do not match"
    And I stay on the Create an Account form

  Scenario: A weak password is rejected
    When I fill the form with name "Auto Signup", email "weak.check@example.com", password "abc" and confirm password "abc"
    And I agree to the Terms and Privacy Policy
    And I tap Sign Up
    Then I see the sign-up error "Password must be at least 8 characters and include 1 uppercase letter, 1 number, and 1 special character"
    And I stay on the Create an Account form

  Scenario Outline: Sign Up stays disabled until every field is filled and the terms are accepted
    When I fill the form with name "<name>", email "mismatch.check@example.com", password "Auto@12345" and confirm password "Auto@12345"
    And I agree to the Terms and Privacy Policy
    Then the Sign Up button is <state>

    Examples:
      | name        | state    |
      |             | disabled |
      | Auto Signup | enabled  |

  Scenario: Sign Up stays disabled without accepting the terms
    When I fill the form with name "Auto Signup", email "mismatch.check@example.com", password "Auto@12345" and confirm password "Auto@12345"
    Then the Sign Up button is disabled
