@search-filters
Feature: Search filters - Transcriptions, Summaries, Folders
  Transcriptions and Summaries only find recordings with a summary, so the test imports its own audio and
  summarises it (1 AI generation per scenario). The Folders filter uses a folder the test makes.
  The audio says: release next Friday, Rahul fixes the refresh bug by Wednesday, Priya tests import.
  Everything made here is deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Transcriptions filter finds words spoken in the recording
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    And I open the imported recording
    And I generate an Auto summary
    And I note the recording's title
    When I search "refresh bug" with the "Transcriptions" filter
    Then a result for the recording shows text with "refresh bug"

  Scenario: Summaries filter finds words in the summary
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    And I open the imported recording
    And I generate an Auto summary
    And I note the recording's title
    When I search "Priya" with the "Summaries" filter
    Then a result for the recording is shown

  Scenario: Folders filter finds a folder by name
    Given I have made a folder named "Search Me Folder"
    When I search the folder's name with the "Folders" filter
    Then the folder is the result
