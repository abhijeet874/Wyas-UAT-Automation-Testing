@google @keep-app-open
Feature: Sign in with Google

Scenario: Sign in with Google using an account already on the phone
    Given I am logged out on the start screen
    When I sign in with Google using the account already on the phone
    Then I am on Home
    And My Profile shows the Google account email