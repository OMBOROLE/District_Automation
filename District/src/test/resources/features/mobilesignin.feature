@cucumber @signin
Feature: Sign In with Invalid Mobile Number
  As a visitor to district.in
  I want to attempt Sign In using an invalid mobile number
  So that I can verify the validation error message is displayed

  Background:
    Given the user is on the district.in home page

  Scenario: TC-03 – Sign In with invalid mobile number shows a validation error
    When  the user clicks the Sign In button
    Then  the mobile number sign-in modal is displayed
    When  the user enters invalid mobile number "123456789012"
    And   the user clicks Continue
    Then  a validation error message is displayed for the invalid number
