@ask-one-chat
Feature: Ask One chat - question and answer, Send button state
  Bottom "Ask One" tab. Questions start with a unique tag so the chat they create is deleted at the end.
  App 1.0.8 refuses general questions ("I'm scoped to meeting analysis…"); the user confirmed this is a bug
  (27 Oct), so this scenario asks a general question and fails until it is answered again. 1 AI answer. Voice input (mic) is not automated (the phone's mic cannot be fed a test audio; user's decision).

  Background:
    Given the test account is on Home
    And I am on the Ask One tab

  Scenario: Ask a question and get an answer
    When I ask Ask One "What is 2 plus 3? Reply with the number only."
    Then the question is shown and the answer mentions "5"

  Scenario: Send button disabled when the box is empty
    Then the send button is disabled
    When I type "hello" in the Ask One box
    Then the send button is enabled
    When I empty the Ask One box
    Then the send button is disabled
