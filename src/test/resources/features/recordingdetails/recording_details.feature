@recording-details
Feature: Recording details - info, ⋮ menu, rename, delete
  A short test recording is made first (through the connected device) and opened. It is deleted at the end.

  Background:
    Given the test account is on Home
    And the recording device is connected
    And I have made a 6-second test recording

  Scenario: Recording screen shows date, duration and source (Call / Note)
    When I open the test recording
    Then it shows today's date, its length and its source

  Scenario: ⋮ menu shows Rename, Share Transcript, Share, Delete Recording
    When I open the test recording
    Then on the Transcript tab the ⋮ menu shows "Rename, Share Transcript, Share, Delete Recording"

  Scenario: Files shows "No Transcript Yet" before a summary
    When I open the test recording
    Then Files shows "No Transcript Yet" before any summary

  Scenario: Rename a recording
    When I open the test recording
    And I rename it to "Auto Renamed"
    Then the new name shows on the recording and, after a relaunch, on Home

  Scenario: Delete a recording from the ⋮ menu
    When I open the test recording
    And I delete it from the ⋮ menu
    Then after a relaunch it is no longer in All Recordings

  Scenario: "Delete from Oneverse Device" also removes the file from the device
    When I open the test recording
    And I note the recording's file name on the device
    Then Device Storage lists that file
    When I delete it from the ⋮ menu with Delete from Oneverse Device ticked
    Then after a relaunch it is no longer in All Recordings
    And Device Storage no longer lists that file
