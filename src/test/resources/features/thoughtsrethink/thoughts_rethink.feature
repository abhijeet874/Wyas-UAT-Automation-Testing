@thoughts-rethink
Feature: Thoughts rethink - AI rewrites a thought
  Each Rethink uses AI tokens: 5 in this module. The test thought is deleted at the end.
  Speaking the instruction stays manual.

  Background:
    Given the test account is on Home
    And a test thought with a long text is open

  Scenario: Shorten it adds a shorter version, keeps V1 and retitles the thought
    When I Rethink it with "Shorten it"
    Then a version tab "V2.Shorten it" is added with a shorter text
    And V1.Original still has the original text
    And the AI has given the thought a title

  Scenario: Rethink chips each add a version
    When I Rethink it with "Make this a bullet list"
    And I Rethink it with "Make it polite"
    And I Rethink it with "Turn this into an email"
    Then there are 4 versions

  Scenario: Own Rethink instruction
    When I open Rethink with an empty instruction
    Then the Rethink send button is disabled
    When I type the instruction "Make it one short sentence" and send it
    Then there are 2 versions
