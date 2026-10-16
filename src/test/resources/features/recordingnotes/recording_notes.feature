@recording-notes
Feature: Recording notes - add a note while recording
  The note button on the recording screen adds a time-stamped note, which later shows in the recording's Notes tab.
  The recording is deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Add a note while recording
    When I start recording and after 4 seconds add a note
    Then the note card shows the note with its time in the recording
    And I stop that recording

  Scenario: Note shows in the Notes tab
    When I start recording and after 4 seconds add a note
    And I stop that recording
    Then the recording's Notes tab shows the note
