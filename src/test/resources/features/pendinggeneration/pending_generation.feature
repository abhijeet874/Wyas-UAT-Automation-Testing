@pending-generation
Feature: Pending Generation - Tap to Generate, Generate All
  Recordings without a summary wait in Home → Pending Generation. Uses AI tokens (one summary per scenario).
  Generate All summarises every waiting recording, however many there are (counted at run time); recordings not made
  by the test get a summary too, and some may get none (unclear audio) without failing the test; the test's own
  clear recording must always get one. Skipped only when more than generateAllMaxWaiting (config) recordings wait.

  Background:
    Given the test account is on Home
    And I have imported the test audio file "clear_meeting_speech.m4a"

  Scenario: Pending Generation - Tap to Generate on one recording
    When I open the Pending Generation list
    Then the imported recording waits there with Tap to Generate
    When I tap Tap to Generate on the imported recording
    Then the app says a summary was generated for 1 recording
    And the imported recording is no longer waiting and the list has one less

  Scenario: Pending Generation - Generate All
    When I open the Pending Generation list
    And I tap Generate All
    Then the app says how many recordings were summarised, at most every waiting one
    And the test recording is no longer waiting
