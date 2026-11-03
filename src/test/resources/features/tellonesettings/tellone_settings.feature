@tellone-settings
Feature: TellOne settings - styles, cleanup, history, bubble and keyboard
  Each scenario checks a setting is saved (also after a relaunch). Every changed setting is put back at the end.
  Whether a style or cleanup changes dictated text needs speaking and stays manual.

  Background:
    Given the test account is on Home

  Scenario: TellOne Settings opens from My Profile
    When I open TellOne settings from My Profile
    Then TellOne settings shows Languages, Writing Styles and Personal Dictionary

  Scenario: Writing style is saved
    Given TellOne settings is open
    When I change Writing Styles to another style
    Then Writing Styles shows the new style, also after a relaunch

  Scenario: Auto cleanup is saved
    Given TellOne settings is open
    When I flip the "Auto cleanup" switch
    Then the "Auto cleanup" switch is flipped, also after a relaunch

  Scenario: Save dictation history is saved, and Auto-delete hides while it is OFF
    Given TellOne settings is open
    When I flip the "Save dictation history" switch
    Then the "Save dictation history" switch is flipped, also after a relaunch
    And "Auto-delete my history" shows only while Save dictation history is ON

  Scenario: Auto-delete my history is saved
    Given TellOne settings is open
    When I flip the "Auto-delete my history" switch
    Then the "Auto-delete my history" switch is flipped, also after a relaunch

  Scenario: Bubble & keyboard page
    Given TellOne settings is open
    When I open Bubble & keyboard
    Then it shows Microphone, the dictation bubble, Notifications, Battery and the Oneverse keyboard

  Scenario: Bubble Turn on and keyboard Open
    Given TellOne settings is open
    When I open Bubble & keyboard
    Then Turn on asks first and Not now closes the question
    And Open shows the Android keyboard settings
