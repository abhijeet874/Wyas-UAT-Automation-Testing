@device
Feature: Forget and re-pair the recording device
  My Profile → My Devices → device → Forget Device, then Add Device → pick it by serial number → Connect
  → name it. Other people's Oneverse devices nearby also show up in Add Device, so ours is picked by its serial.
  Only one scenario on purpose: no other module connects or disconnects the device.
  Needs the device switched on and paired once by hand. If this fails half-way, clean-up pairs it again.

  Scenario: Forget the device and connect it again
    Given the test account is on Home
    And the recording device is connected
    When I forget the device in My Devices
    Then My Devices shows no devices and Home says it is not connected
    When I add the same device again by its serial number and give it back its name
    Then Home shows the device connected under its name
