@import-file
Feature: Import an audio file from the phone
  Bottom "Recording" tab → "Import File" → Android file picker → pick the file → "Upload Complete".
  The test copies its own audio file to the phone first (unique name per run), so it never depends on
  the device's Pending Import list. The imported recording and the copied file are removed at the end.

  Background:
    Given the test account is on Home

  Scenario: Import a speech audio file
    When I import the test audio file "clear_meeting_speech.m4a" with Import File
    Then the imported file appears at the top of All Recordings under its file name
    And its length on the card is about 29 seconds
    And Pending Generation has gone up by 1 after the import
