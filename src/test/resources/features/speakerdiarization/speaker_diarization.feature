@speaker-diarization
Feature: Speaker Diarization - the transcript is split by speaker
  My Profile → Preferences → Transcription Preferences → "Speaker Diarization". The test's own audio has two
  voices taking turns. The switch is put back as it was, and the recording is deleted at the end (1 AI generation).

  Background:
    Given the test account is on Home

  Scenario: Speaker Diarization splits the transcript by speaker
    Given Speaker Diarization is turned on
    And I have imported the test audio file "clear_meeting_speech.m4a"
    When I open the imported recording
    And I generate an Auto summary
    Then the transcript is split into turns of at least 2 different speakers
