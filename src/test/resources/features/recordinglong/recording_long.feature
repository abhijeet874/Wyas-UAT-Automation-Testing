@recording-long
Feature: Recording long, screen off and in the background
  The recorder keeps going for minutes, with the screen off and with the app in the background.
  The screen-off case locks the phone for 20 s on purpose and unlocks it again; please do not touch the phone then.
  Recordings are deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Long recording (30 seconds)
    When I start a recording and keep it running for 32 seconds
    And I stop it and it is saved
    Then the saved recording is at least 30 seconds long

  Scenario: Recording continues with the screen off
    When I start a recording and keep it running for 3 seconds
    And I switch the screen off for 20 seconds
    Then the recording timer kept counting meanwhile
    When I stop it and it is saved
    Then the saved recording is at least 20 seconds long

  Scenario: Recording continues in the background
    When I start a recording and keep it running for 3 seconds
    And I send the app to the background for 20 seconds
    Then the recording timer kept counting meanwhile
    When I stop it and it is saved
    Then the saved recording is at least 20 seconds long
