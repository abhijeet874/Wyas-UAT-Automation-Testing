@device-connection
Feature: Device connection - disconnect / reconnect, Hide Device
  Works with whatever device is connected to the account; skipped when none is. The device is never forgotten.
  Clean-up always reconnects the device and puts Hide Device back as it was.

  Background:
    Given the test account is on Home
    And the account's recording device is connected, otherwise the scenario is skipped

  Scenario: Disconnect the device and reconnect it
    When I disconnect it from the device details
    Then the device details say Not Connected with a Connect Device button
    And My Devices lists it as Not Connected
    And Home shows the device without its battery and a Connect button
    When I connect it again from the device details
    Then the device details say Connected via Bluetooth
    And after a relaunch Home shows the device with its battery

  Scenario: Hide Device stays on after a relaunch and is turned off again
    When I turn Hide Device on
    Then after a relaunch Hide Device is still on and the device is still connected
    When I turn Hide Device off
    Then after a relaunch Hide Device is still off and the device is still connected
