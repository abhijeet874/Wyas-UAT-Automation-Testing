@tellone-languages
Feature: TellOne languages - Dictation Languages
  TellOne supports English, Hindi and Hinglish only, so only these are chosen. The account's languages
  and Auto-detect are put back at the end.

  Background:
    Given the test account is on Home
    And TellOne settings is open

  Scenario: Choose English, Hindi and Hinglish
    When I choose English, Hindi and Hinglish and save
    Then Languages shows English, Hindi and Hinglish, also after a relaunch

  Scenario: Language search
    When I search the languages for "Hin"
    Then the list shows Hindi and Hinglish

  Scenario: Auto-detect language is saved
    When I flip Auto-detect language and save
    Then Auto-detect language is flipped, also after a relaunch

  Scenario: Saving with no language is not allowed
    When I remove every chosen language
    Then Save & Close is disabled, and closing without saving keeps the languages
