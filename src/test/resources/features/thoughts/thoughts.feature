@thoughts
Feature: Thoughts - write, dictate, rename, search and delete
    Typed test thoughts start with "ATh<time>" and are deleted at the end. Dictating makes the PC speak the
    sentence through its speakers (Windows speech), so the phone must be near the PC with the volume up; the
    dictated thought is found again by the start of its transcript.

    Background:
        Given the test account is on Home
        And the Thoughts tab is open

    Scenario: Thoughts tab shows its parts
        Then it shows the item count, Search thoughts and Add Thought

    Scenario: With no thoughts the empty message is shown
        Then with no thoughts it says No thoughts yet

    Scenario: Add a thought
        When I add a test thought
        Then the thought is listed and the item count goes up by 1

    Scenario: Dictate a thought
        When I add a thought by dictating "Remember to book the flight to Boston next Tuesday"
        Then the dictated thought text mentions "flight, Boston, Tuesday"
        And the dictated thought is listed with its text and the item count goes up by 1

    Scenario: An empty thought is not saved
        When I open Add Thought and go back without typing
        Then no thought is added

    Scenario: Word count and formatting buttons
        When I type a test thought of 8 words
        Then the word count shows 8 words
        And the formatting buttons Bold, Italic, Underline, Strikethrough, Heading, Bulleted list, Numbered list and Quote turn on when tapped

    Scenario: Rename a thought
        When I add a test thought
        And I rename the test thought
        Then the list shows the new title

    Scenario: Delete a thought - Cancel keeps it, Delete removes it
        When I add a test thought
        And I delete the test thought and tap Cancel
        Then the thought is kept
        When I delete the test thought and tap Delete
        Then the thought is gone and the item count is back

    Scenario: Search thoughts
        When I add a test thought
        Then searching thoughts finds it, and a text that is not there shows No thoughts match your search.
