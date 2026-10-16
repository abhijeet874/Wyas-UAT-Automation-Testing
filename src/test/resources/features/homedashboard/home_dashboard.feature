@home-dashboard
Feature: Home dashboard - device chip and pending counts
  The top of Home shows the connected device with its battery, and two cards with how many recordings wait
  to be imported and to be summarised. Needs the device connected to the test account.

  Background:
    Given the test account is on Home
    And the recording device is connected

  Scenario: Home shows the connected device name and battery %
    Then Home shows the connected device's name and battery, same as My Devices

  Scenario: Pending Import card count matches the Pending Import list
    Then the "Pending Import" card count matches its list

  Scenario: Pending Generation card count matches the Pending Generation list
    Then the "Pending Generation" card count matches its list
