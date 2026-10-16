@recording-player
Feature: Recording player - play, pause, seek
  The audio player on a recording's Files tab. Uses the imported 29-second test audio, deleted at the end.

  Background:
    Given the test account is on Home
    And I have imported the test audio file "clear_meeting_speech.m4a"
    When I open its player in Files

  Scenario: Play audio in the player
    When I tap play and wait 4 seconds
    Then the current time has moved forward

  Scenario: Pause audio in the player
    When I tap play and wait 3 seconds
    And I tap pause
    Then the current time stays the same for 3 seconds

  Scenario: Seek audio in the player
    When I tap forward 15 seconds
    Then the current time jumps about 15 seconds ahead
    When I tap the waveform at 75%
    Then the current time is about 75% of the length
