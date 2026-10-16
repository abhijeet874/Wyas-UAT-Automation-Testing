@diarization-setting
Feature: Settings - Speaker Diarization on/off is kept after relaunch
  My Profile → Preferences → Transcription Preferences → "Speaker Diarization". The switch is put back as it was
  before the scenario at the end. No AI is used.

  Background:
    Given the test account is on Home

  Scenario: Speaker Diarization on/off is kept after relaunch
    Given Speaker Diarization is turned on
    Then after a relaunch Speaker Diarization is still on
    Given Speaker Diarization is turned off
    Then after a relaunch Speaker Diarization is still off
