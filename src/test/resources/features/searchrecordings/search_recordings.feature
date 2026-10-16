@search-recordings
Feature: Search recordings by name
  Bottom "Search" tab with the "Recordings" filter. The test imports its own audio (unique file name) and
  searches for it; the recording is deleted at the end. No AI is used.

  Background:
    Given the test account is on Home

  Scenario: Search recordings by name
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I search Recordings for the imported recording's name
    Then the search shows the imported recording

  Scenario: "No Recordings Found" for no match
    When I search Recordings for a name no recording has
    Then the search says "No Recordings Found"

  Scenario: Clear the search text
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I search Recordings for the imported recording's name
    Then the search shows the imported recording
    When I clear the search text with the cross
    Then the search box is empty and the imported recording is no longer listed
