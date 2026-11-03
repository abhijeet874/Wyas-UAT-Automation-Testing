@tellone-dictionary
Feature: TellOne dictionary - Personal Dictionary
  Test words are made-up letter words with the time in them; each one is deleted at the end.
  Whether a word is spelled right in a dictation needs speaking and stays manual.

  Background:
    Given the test account is on Home
    And TellOne settings is open

  Scenario: Add a word
    When I add a test word to Personal Dictionary
    Then the word is listed and the word count goes up by 1

  Scenario: Add word is disabled while the word is empty
    When I open the Add word sheet
    Then its Add word button is disabled while the word box is empty

  Scenario: Add a word with Fix how a word is heard
    When I add a test word with Fix how a word is heard
    Then the list shows it as "<heard> written as <word>"

  Scenario: Search Personal Dictionary
    When I add a test word to Personal Dictionary
    Then searching Personal Dictionary finds it, and a word that is not there shows No words match your search.

  Scenario: Delete a word
    When I add a test word to Personal Dictionary
    And I delete the test word
    Then the word is gone and the word count is back
