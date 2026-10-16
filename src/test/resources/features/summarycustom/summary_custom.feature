@summary-custom
Feature: Custom summaries - Custom Generate, Hindi, several summaries, Try Again
  Each scenario imports the test's own audio (clear speech, or noise only) and deletes it at the end.
  Every generation uses AI tokens: this feature makes about 9 (Add New needs a first summary).
  The clear audio says: release next Friday, Rahul fixes the refresh bug by Wednesday, Priya tests import.

  Background:
    Given the test account is on Home

  Scenario: Custom Generate from the Generate panel follows the prompt
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I open the imported recording
    And I generate with Custom Generate in "English" with the prompt "List only the action items, one per line, each starting with the person's name. Nothing else."
    Then the summary follows the prompt: it mentions "Rahul, Priya" and has no "Agenda and Topics" section

  Scenario: Summary in Hindi with Custom Generate
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I open the imported recording
    And I generate with Custom Generate in "Hindi" with the prompt "Summarise this meeting."
    Then the summary is written in Hindi

  Scenario: Summary in Hindi with Add New
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I open the imported recording
    And I generate an Auto summary
    And I add a new summary titled "Hindi Summary" in "Hindi"
    Then the summary is written in Hindi

  Scenario: Several custom summaries on one recording
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I open the imported recording
    And I generate an Auto summary
    And I add a new summary titled "Owners" with the instruction "Who has to do what?"
    And I add a new summary titled "Dates" with the instruction "List every date or day mentioned."
    Then after a relaunch the recording has the summary tabs "Owners, Dates", each with text

  Scenario: Try Again after "Couldn't Generate Summary"
    Given I have imported the test audio file "unclear_noise_only.m4a"
    When I open the imported recording
    And I generate an Auto summary
    Then the app says it couldn't generate a summary
    When I tap Try Again
    Then the app tries again and ends with a result
