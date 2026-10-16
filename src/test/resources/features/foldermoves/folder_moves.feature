@folder-moves
Feature: Folder moves, search inside a folder, folder colour
  Inside a folder: long-press a recording → ⋮ → Move to Another Folder / Move to Home.
  Recordings are test audio files imported by the scenario; folders get the time added to their names.
  Everything made here is deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Move a recording between folders
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    And the imported recording is in a new folder "From Folder"
    And another new folder "To Folder"
    When I move the recording from the first folder to the second with Move to Another Folder
    Then after a relaunch the first folder has 0 items and the second has 1 item with the recording

  Scenario: Move a recording out of a folder
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    And the imported recording is in a new folder "Out Folder"
    When I move the recording out of the folder with Move to Home
    Then after a relaunch the folder has 0 items and Home lists the recording outside any folder

  Scenario: Search inside a folder
    Given I have imported the test audio file "clear_meeting_speech.m4a" 2 times under different names
    And the imported recordings are in a new folder "Search Folder"
    When I search the folder for the last imported recording's name
    Then only that recording is shown in the folder
    When I search the folder for text no recording has
    Then the folder shows No Recordings Match

  Scenario: Folder colour
    When I create a new folder "Colour Folder" with colour number 3
    Then after a relaunch the folder icon has the picked colour
