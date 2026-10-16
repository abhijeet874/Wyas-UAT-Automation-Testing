@app-tour
Feature: General - App tour on Home
  The tour shows only once per account, so each scenario signs up a brand-new account with a temporary
  mail.tm email (never the test account). The number and names of the tour steps are read at run time.
  The test account is logged back in at the end.

  Scenario: App tour: Continue through all steps
    Given a new account made with a temporary email is logged in
    Then the app tour starts on Home
    When I tap Continue on every tour step and Finish on the last
    Then the tour went through several different steps and ended
    And the tour does not come back after a relaunch

  Scenario: App tour: Skip
    Given a new account made with a temporary email is logged in
    Then the app tour starts on Home
    When I tap Skip on the first tour step
    Then no tour card is left on Home
    And the tour does not come back after a relaunch
