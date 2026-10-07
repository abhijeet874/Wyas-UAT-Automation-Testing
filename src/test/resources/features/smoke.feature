@smoke
Feature: App smoke test
  Basic check that the app opens on the phone.

  Scenario: App opens on the real device
    When the app is launched
    Then the app should be in the foreground
    And the screen should not be empty
