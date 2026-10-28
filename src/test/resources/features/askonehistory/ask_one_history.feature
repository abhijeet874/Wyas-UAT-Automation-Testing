@ask-one-history
Feature: Ask One Chat History - open, New Chat, Archived, close
  The round icon at the top right of the Ask One tab opens Chat History. Chats already on the account are only
  counted, never changed. Chats the test makes (unique tag first) and its "New Chat" entries are deleted at the end.

  Background:
    Given the test account is on Home
    And I am on the Ask One tab

  Scenario: Chat History opens ("No Active Chats" when there are none)
    When I open Chat History
    Then Chat History shows its chats, New Chat and Archived, or No Active Chats when there are none

  Scenario: Start a New Chat
    Given I ask Ask One "What can you help me with? Answer in one sentence."
    When I open Chat History
    Then Chat History lists the chat
    When I start a New Chat from Chat History
    Then an empty chat opens and the earlier chat stays in Chat History

  Scenario: Archived chats open
    Given I ask Ask One "What can you help me with? Answer in one sentence."
    When I open Chat History
    And I archive the chat
    Then the chat is no longer in the active list
    When I open Archived
    Then Archived lists the chat

  Scenario: Close Chat History
    When I open Chat History
    And I close Chat History with the cross
    Then Chat History is closed and the Ask One box is shown
