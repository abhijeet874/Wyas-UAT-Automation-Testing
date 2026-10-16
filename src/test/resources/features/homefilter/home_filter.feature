@home-filter
Feature: Home filter - date range
  The filter next to "All Recordings" narrows the list to a date range. A short test recording is made first so
  today always has at least one recording; it is deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: Filter opens with a Date Range (From / To)
    When I open the filter on Home
    Then the filter shows a Date Range with From and To, Clear and Apply Filter

  Scenario: Filter by date range shows only recordings in that range
    Given I have made a 5-second test recording
    When I open the filter on Home
    And I filter from today to today
    Then only today's recordings are listed, including the test recording

  Scenario: Clear filter shows all recordings again
    Given I have made a 5-second test recording
    When I open the filter on Home
    And I filter from today to today
    And I clear the filter
    Then the list shows the same dates as before filtering
