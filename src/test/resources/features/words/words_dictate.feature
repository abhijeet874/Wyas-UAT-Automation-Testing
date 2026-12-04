@words-dictate
Feature: Words - dictate with the mic
    The PC speaks the phrases through its speakers (Windows speech), so the phone must be near the PC with the
    volume up. The History entry this makes is deleted at the end (the weekly word total cannot be put back).
    The phrases avoid starting a sentence with "The", which the app's speech recognition often drops.

    Background:
        Given the test account is on Home
        And the Words tab is open

    Scenario: Dictated phrases come out as plain text
        When I tap the plus button
        And I tap the mic and say these phrases:
            | Please call the doctor tomorrow morning. |
            | We meet on Monday afternoon.             |
            | Thank you.                               |
        And I tap the mic again to stop
        Then the text box holds exactly what I said
