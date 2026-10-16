@import-file-rules
Feature: Import File refuses non-audio files, and the same file can be imported twice
  The test makes its own files (unique names) in the phone's Download folder and picks them from the
  file picker's Downloads folder. Recordings and files it made are removed at the end.

  Background:
    Given the test account is on Home

  Scenario: Unsupported file type is rejected
    When I put a text file with the extension ".txt" on the phone
    And I open Import File and find that file in Downloads
    Then the file picker does not let me pick it
    And no recording named after the file is added, even after a relaunch

  Scenario: A text file renamed to .m4a is rejected
    When I put a text file with the extension ".m4a" on the phone
    And I open Import File and find that file in Downloads
    And I pick it
    Then the app says the upload failed
    And no recording named after the file is added, even after a relaunch

  Scenario: Same file imported twice
    When I put the test audio file "clear_meeting_speech.m4a" on the phone
    And I import that same file 2 times
    Then All Recordings has 2 separate recordings with that file name after a relaunch
