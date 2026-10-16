@login-flows
Feature: Login flows - welcome screens, log out, staying logged in, Forgot Password
  The screens before login, logging out, the session surviving an app restart, and resetting a forgotten
  password. The password is reset on a NEW account made with a temporary email (its inbox can be read),
  never on the test account. At the end the test account is logged back in.

  Scenario: Welcome screen shows Get Started
    Given I am logged out on the Welcome screen
    Then the Welcome screen shows Get Started

  Scenario: Sign-in options show Google, Microsoft, Apple and Email
    Given I am logged out on the Welcome screen
    When I tap Get Started
    Then the sign-in options "Connect with Google, Connect with Microsoft, Connect with Apple, Continue with Email" are shown

  Scenario: Back from the email form returns to sign-in options
    Given I am logged out on the Welcome screen
    When I tap Get Started
    And I open Continue with Email and go back
    Then the sign-in options screen is shown again

  Scenario: Log out from My Profile
    Given the test account is on Home
    When I log out from My Profile
    Then the Welcome screen shows Get Started
    And the app is still on the Welcome screen after a relaunch

  Scenario: User stays logged in after the app is restarted
    Given the test account is on Home
    When I close and reopen the app
    Then Home opens without logging in and My Profile shows the test account

  Scenario: Forgot Password - wrong OTP shows an error
    Given I am logged out and on the email login screen
    When I ask for a password reset for the test account
    And I enter the OTP "000000"
    Then I see "Incorrect OTP entered" and stay on the OTP screen

  Scenario: Forgot Password - OTP email, new password, log in with the new password
    Given a new account made with a temporary email, now logged out on the email login screen
    When I ask for a password reset for that email
    Then the password reset OTP email arrives
    When I enter the OTP from that email
    And I set the new password "Reset@54321"
    Then the app confirms the password was updated
    And logging in with the old password shows "Invalid Email ID or Password"
    And logging in with the new password "Reset@54321" opens Home for that account
