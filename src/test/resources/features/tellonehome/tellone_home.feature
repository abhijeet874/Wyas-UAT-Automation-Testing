@tellone-home
Feature: TellOne home - the TellOne tab
  The TellOne tab shows this week's dictated words, a bar per day, History, Manage, Filter and Dictate.
  Nothing is changed on the account.

  Background:
    Given the test account is on Home
    And the TellOne tab is open

  Scenario: TellOne tab shows the week total, day bars, History and buttons
    Then the TellOne tab shows the week total, 7 day bars, History, Manage, Filter and Dictate

  Scenario: With no dictations the empty message is shown
    Then with nothing dictated it says Nothing dictated yet

  Scenario: Tapping a day bar shows that day's word count
    When I tap a day bar
    Then that day's word count shows on top

  Scenario: TellOne filter sheet
    When I open the TellOne filter
    Then the filter shows From, To, Newest first, Oldest first, and Clear all is disabled

  Scenario: Manage opens TellOne settings
    When I tap Manage
    Then TellOne settings opens
