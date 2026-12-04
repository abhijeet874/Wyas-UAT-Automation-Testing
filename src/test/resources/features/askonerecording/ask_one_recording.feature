@ask-one-recording
Feature: Ask One about a recording
    Inside a recording, the Ask One tab answers questions from that recording. The test imports its own audio,
    summarises it (the transcript comes with the summary) and asks one question: 2 AI uses. Deleted at the end.
    The audio says: Rahul fixes the refresh bug by Wednesday.

    Background:
        Given the test account is on Home

    Scenario: Ask One answers a question about the recording
        Given I have imported the test audio file "clear_meeting_speech.m4a"
        When I open the imported recording
        And I generate an Auto summary
        And I ask the recording "Who will fix the refresh bug and by when?"
        Then the answer mentions "Rahul, Wednesday"
