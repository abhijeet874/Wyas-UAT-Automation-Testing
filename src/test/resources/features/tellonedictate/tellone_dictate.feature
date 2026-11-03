@tellone-dictate
Feature: TellOne dictate - the Dictate screen
  Speaking is not automated (the test cannot speak into the phone's mic); text is typed into the box instead.
  The chip style and the box are put back at the end.

  Background:
    Given the test account is on Home
    And the TellOne tab is open
    And the Dictate screen is open

  Scenario: Dictate screen shows its parts
    Then it shows the text box, Clean up filler words, the style chip, Copy and the mic

  Scenario: Copy is disabled when empty and enabled with text
    Then Copy is disabled
    When I type "TellOne copy check" in the dictation box
    Then Copy is enabled

  Scenario: Copy puts the text on the clipboard
    When I type "TellOne clipboard check" in the dictation box
    And I tap Copy
    Then the clipboard holds "TellOne clipboard check"

  Scenario: The style chip offers four styles and shows the chosen one
    Then the style chip lists Formal, Casual, Very casual and Excited
    When I pick a different style on the chip
    Then the chip shows that style
