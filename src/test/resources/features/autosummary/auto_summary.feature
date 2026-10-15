@auto-summary
Feature: Auto Generate Summary setting
  My Profile → Preferences → Summary Preferences → "Auto Generate Summary".
  ON: every new recording or upload gets a summary by itself. OFF: it waits for "Generate".
  The setting is put back the way it was at the end. The ON scenario uses AI tokens once.

  Background:
    Given the test account is on Home

  Scenario: With Auto Generate Summary off, an upload waits for Generate
    Given Auto Generate Summary is turned off
    Then Auto Generate Summary is still off after relaunching the app
    When I import the test audio file "clear_meeting_speech.m4a" with Import File
    Then Pending Generation has gone up by 1 after the import
    And the recording is waiting for Generate

  Scenario: With Auto Generate Summary on, an upload gets a summary by itself
    Given Auto Generate Summary is turned on
    Then Auto Generate Summary is still on after relaunching the app
    When I import the test audio file "clear_meeting_speech.m4a" with Import File
    Then the recording gets a summary by itself that mentions "Rahul"
