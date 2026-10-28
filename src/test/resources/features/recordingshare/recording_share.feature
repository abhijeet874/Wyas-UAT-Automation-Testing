@recording-share
Feature: Recording share - audio, link, transcript
  Sharing opens the Android share sheet; the test checks what it offers and closes it without sending anything.
  Sharing the transcript needs one AI summary (uses AI tokens). Test recordings are deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Share a recording
    Given I have made a 5-second test recording
    When I open that recording
    And I share its audio
    Then the Android share sheet offers the file "<title>.m4a"

  # App 1.0.8 removed "Share Link" (Share offers only "Share Audio"). The user confirmed this is a bug (27 Oct), so
  # this scenario fails until the option is back.
  Scenario: Share a recording link
    Given I have made a 5-second test recording
    When I open that recording
    And I share its link
    Then the Android share sheet offers a link starting with "https://app.oneverse.io/share/"

  Scenario: Share the transcript
    Given I have imported the test audio file "clear_meeting_speech.m4a"
    When I open that recording
    And I generate its Auto summary
    And I share the transcript as PDF
    Then the Android share sheet opens with the transcript file
