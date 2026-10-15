@folders
Feature: Folders
  Folder tab → New → name → Create. Recordings go into a folder with long-press → "Move or Drop File".
  Folder names get the time added, so each run makes fresh ones. Everything made here is deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Create a folder
    When I create a folder named "Auto Folder"
    Then the folder is listed with 0 items

  Scenario: Cancel does not create a folder
    When I start a folder named "Cancelled Folder" but cancel
    Then no such folder exists

  Scenario: Move a recording into a folder, then delete the folder but keep the recording
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I create a folder named "Auto Folder"
    And I move the imported recording into the folder
    Then the folder is listed with 1 items
    And the folder contains the imported recording
    When I delete the folder but keep its recordings
    Then the folder is gone
    And the imported recording is still in All Recordings

  Scenario: Delete a folder together with its recordings
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I create a folder named "Auto Folder"
    And I move the imported recording into the folder
    And I delete the folder together with its recordings
    Then the folder is gone
    And the imported recording is no longer in All Recordings

  Scenario: Rename a folder
    When I create a folder named "Auto Folder"
    And I rename the folder to "Renamed Folder"
    Then the folder is listed with 0 items
