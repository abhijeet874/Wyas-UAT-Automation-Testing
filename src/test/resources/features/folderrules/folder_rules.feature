@folder-rules
Feature: Folder rules: empty state, folder count, names the app refuses
  Counts are read from the screen before and after, so the account may have any number of folders.
  Folder names get the time added; folders made here are deleted at the end.

  Background:
    Given the test account is on Home

  Scenario: No Folders Yet shows when there are no folders
    Given the account has no folders
    Then the Folders tab shows No Folders Yet with a New Folder button

  Scenario: Folder count updates when a folder is created and deleted
    Given I note the folder count
    When I create a new folder "Count Folder"
    Then the folder count has gone up by 1 after a relaunch, with the right word
    When I delete that folder
    Then the folder count is back to what it was after a relaunch

  Scenario: Duplicate folder name is refused
    Given I note the folder count
    And I create a new folder "Same Name Folder"
    When I try to create another folder with the same name
    Then the New Folder pop-up stays open
    And after cancelling and relaunching there is still only one folder with that name

  Scenario: Empty folder name is refused
    Given I note the folder count
    When I try to create a folder with an empty name
    Then the New Folder pop-up stays open
    When I try to create a folder whose name is only spaces
    Then the New Folder pop-up stays open
    And after cancelling and relaunching the folder count has not changed
