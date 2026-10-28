@login
Feature: Login with email and password
  Sign-in options → "Continue with Email" → Email + Password → "Log In" (app 1.0.8 has no Welcome / Get Started).
  The test account comes from credentials.properties. "<account email>" / "<account password>"
  in a step mean that account's real email / password.
  Every scenario starts logged out, and the app is logged back in at the end.

  Background:
    Given I am logged out and on the email login screen

  @smoke
  Scenario: Log in with the correct email and password
    When I log in with the test account
    Then I land on Home and My Profile shows my name and email

  Scenario: Wrong password is rejected
    When I log in with email "<account email>" and password "WrongPass@1"
    Then I see the login error "Invalid Email ID or Password"
    And I stay on the email login screen

  Scenario: Email that has no account is rejected
    When I log in with email "no.such.user.zz91@gmail.com" and password "WrongPass@1"
    Then I see the login error "Invalid Email ID or Password"
    And I stay on the email login screen

  # The app has no email-format check of its own: the server answers "Something went wrong".
  # If the app later shows a proper format message, update the expected text here.
  Scenario: Email in the wrong format is rejected
    When I log in with email "notanemail" and password "WrongPass@1"
    Then I see the login error "Something went wrong"
    And I stay on the email login screen

  Scenario Outline: Log In stays disabled until both fields are filled
    When I enter email "<email>" and password "<password>"
    Then the Log In button is <state>

    Examples:
      | email           | password           | state    |
      |                 |                    | disabled |
      | <account email> |                    | disabled |
      |                 | <account password> | disabled |
      | <account email> | <account password> | enabled  |

  Scenario: Password is hidden until the eye button is tapped
    When I enter the test account password
    Then the password is hidden
    When I tap the show password button
    Then the password is shown as typed

  Scenario: Forgot Password opens the reset screen
    When I tap Forgot Password
    Then the Forgot Password screen opens with a Send OTP button
