@login-flows
Feature: Login flows - sign-in screens, log out, staying logged in, Forgot Password
  The screens before login, logging out, the session surviving an app restart, and resetting a forgotten
  password. The password is reset on a NEW account made with a temporary email (its inbox can be read),
  never on the test account. At the end the test account is logged back in.

  # App 1.0.8 removed the Welcome screen ("Get Started"): logged out, the app opens on the sign-in options.

  Scenario: Logged out, the app opens on the sign-in options
    Given I am logged out on the start screen
    When I close and reopen the app while logged out
    Then the sign-in options are shown

  Scenario: Sign-in options show Google, Microsoft, Apple and Email
    Given I am logged out on the start screen
    Then the sign-in options "Continue with Google, Continue with Microsoft, Continue with Apple, Continue with Email" are shown

  Scenario: Back from the email form returns to sign-in options
    Given I am logged out on the start screen
    When I open Continue with Email and go back
    Then the sign-in options screen is shown again

  Scenario: Log out from My Profile
    Given the test account is on Home
    When I log out from My Profile
    Then the sign-in options are shown
    And the app is still logged out after a relaunch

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
