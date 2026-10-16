@delete-account-request
Feature: Profile - Delete account request
  ALWAYS done on a brand-new account made with a temporary mail.tm email, never on the test account: the request
  email goes to the account's own address. The test only sends the request and reads the email; the confirm link is
  never opened, so no account is deleted. The test account is logged back in at the end.

  Scenario: Delete account request sends a confirmation email
    Given a new account made with a temporary email is logged in
    When I request account deletion from My Profile with the reason "Automation test"
    Then the app says to check the email for the confirmation link
    And the deletion confirmation email reaches the new account's inbox
    And the email has a confirm link, which the test does not open
