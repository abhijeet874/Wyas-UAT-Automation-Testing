@device-storage
Feature: Device details and Device Storage
  My Devices → connected device → details (serial number) → Storage "Manage" → Device Storage (files on the device).
  Works with whatever device is connected; skipped when none is. Only files the test records are deleted from
  the device; test recordings are deleted from the cloud and the device at the end.

  Background:
    Given the test account is on Home
    And a recording device is connected, otherwise the scenario is skipped

  Scenario: Device details show the serial number
    Then the device details show the same serial number as the My Devices card

  Scenario: Device Storage lists the files on the device
    Given I have made a 6-second test recording
    And I note the test recording's file name on the device
    When I open Device Storage
    Then it lists the device's recordings by date and time, newest first, with the test recording's file on top

  Scenario: A recording made in the app appears in Device Storage
    Given I have made a 6-second test recording
    When I note the test recording's file name on the device
    Then Device Storage lists the test recording's file

  Scenario: Delete a file from Device Storage
    Given I have made a 6-second test recording
    And I note the test recording's file name on the device
    And Device Storage lists the test recording's file
    When I delete that file in Device Storage
    Then after a relaunch Device Storage no longer lists the test recording's file
    And the recording is still in All Recordings
