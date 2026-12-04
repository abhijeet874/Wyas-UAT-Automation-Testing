@summary
Feature: AI summary, custom summary and transcript
    A recording gets an AI summary with "Generate"; after that its transcript appears in Files and the AI gives
    it a new title. "Add New" makes another summary from your own instruction.
    Every generation uses AI tokens; this feature makes five: two Auto for the new WAV files, one Auto + one
    custom for the clear speech file, and one failing attempt for the noise file.
    clear_meeting_speech.m4a says: release next Friday, Rahul fixes the refresh bug by Wednesday, Priya tests import.
    team_meeting_discussion.wav: 11-turn discussion between Olivia, Elijah and Charlotte about a bug.
    weekly_standup_report.wav: 14-turn standup between Liam, Sophia, Noah, Amelia, Ava and Oliver.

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

    Scenario: Auto summary for a multi-speaker team meeting
        Given I have imported the test audio file "team_meeting_discussion.wav"
        When I open the imported recording
        And I generate an Auto summary
        Then a summary is shown that mentions "Elijah, Charlotte"
        And the transcript in Files mentions "Charlotte"

    Scenario: Auto summary for a weekly standup recording
        Given I have imported the test audio file "weekly_standup_report.wav"
        When I open the imported recording
        And I generate an Auto summary
        Then a summary is shown that mentions "Liam, Amelia"
        And the transcript in Files mentions "Noah"
