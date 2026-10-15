@recording
Feature: Record audio with the phone microphone
  Bottom "Recording" tab → "Start New Recording" → timer with pause / stop → the app imports the audio
  → it appears at the top of All Recordings and waits in "Pending Generation" (no summary yet: no AI tokens used).
  Counts are read before and compared after. Every recording made here is deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Record a short audio and delete it
    When I record 10 seconds of audio with the phone microphone
    Then the new recording appears at the top of All Recordings
    And Pending Generation has gone up by 1
    When I delete the new recording
    Then the new recording is no longer in All Recordings
    And Pending Generation is back to what it was

  Scenario: Cancelling the delete keeps the recording
    When I record 5 seconds of audio with the phone microphone
    And I start deleting the new recording but cancel
    Then the new recording is still in All Recordings

  Scenario: Pausing stops the timer and resuming continues it
    When I start a new recording with the phone microphone
    And I keep recording for 4 seconds
    And I pause the recording for 4 seconds
    Then the timer did not move while paused
    When I resume the recording for 3 seconds
    And I stop the recording
    Then the new recording appears at the top of All Recordings
