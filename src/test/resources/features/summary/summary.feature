@summary
Feature: AI summary, custom summary and transcript
  A recording gets an AI summary with "Generate"; after that its transcript appears in Files and the AI gives
  it a new title. "Add New" makes another summary from your own instruction.
  Every generation uses AI tokens, so this feature makes only three: one Auto, one custom, one failing attempt.
  The test audio says: release next Friday, Rahul fixes the refresh bug by Wednesday, Priya tests import.

  Background:
    Given the test account is on Home

  Scenario: Auto summary, transcript, and a custom summary with Add New
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I open the imported recording
    And I generate an Auto summary
    Then a summary is shown that mentions "Rahul, Priya"
    And the recording got a new title from the summary
    And the transcript in Files mentions "weekly product meeting, Friday"
    When I add a new summary titled "Bold points" in "English" with the instruction "please give me the bold points of this summary"
    Then a "Bold points" summary tab appears with bullet points that mention "Rahul"

  Scenario: No summary for audio without clear speech
    Given I have imported the test audio file "unclear_noise_only.m4a"
    When I open the imported recording
    And I generate an Auto summary
    Then the app says it couldn't generate a summary because the audio has no clear speech
    When I close the couldn't-generate message
    Then the recording still offers Generate
