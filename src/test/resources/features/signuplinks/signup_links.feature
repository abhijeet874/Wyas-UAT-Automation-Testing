@signup-links
Feature: Sign-up links - Terms and Conditions, Privacy Policy
  The two links under the Create an Account form open in a browser outside the app.
  At the end the test account is logged back in.

  Scenario: Terms and Conditions link opens
    Given I am logged out on the Create an Account form
    When I tap the "Terms and Conditions" link
    Then it opens outside the app in a browser
    And going back returns to the Create an Account form

  Scenario: Privacy Policy link opens
    Given I am logged out on the Create an Account form
    When I tap the "Privacy Policy" link
    Then it opens outside the app in a browser
    And going back returns to the Create an Account form
