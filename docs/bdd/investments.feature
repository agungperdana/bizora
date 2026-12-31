Feature: All investments

  Background:
    Given a user with INVESTMENT_VIEW_ALL

  Scenario: Browse and search
    When the All investments page is opened
    Then investments are shown in small icons, large icons or details view
    And the list can be searched
    And with nothing selected the details pane shows the portfolio

  Scenario: No investments
    Given no investments exist
    Then "This folder is empty." is shown

  Scenario: Actions on a selected investment
    When an investment is selected
    Then Open, Add money, Withdraw and User accounts are available as permitted
    And the same commands are in the context menu

  Scenario: Closed investment
    Given a closed investment is selected
    Then Add money and Withdraw are disabled

  Scenario: Create an investment
    Given the user has INVESTMENT_CREATE
    When "New investment" is saved with investor ID, name, email, phone,
      an initial amount above zero, currency, profit sharing, start date and user accounts
    Then the investment is created with the initial amount in its history
    And a user account named after the email is linked
    And that user is registered in the background with the INVESTOR role if it does not exist
    And the first password of a newly registered user is the user name

  Scenario: Defaults for a new investment
    When the "New investment" form is opened
    Then the currency is IDR unless configured otherwise
    And profit sharing is 50 percent
    And the start date is today

  Scenario Outline: Validation
    When the form is saved with <input>
    Then the investment is not created
    And an error explains why

    Examples:
      | input                                   |
      | a missing mandatory field               |
      | an investor ID longer than 50 characters |
      | an investor ID that already exists      |
      | an email that already has an investment |
      | an invalid email address                |
      | an initial amount of zero               |
      | profit sharing outside 0 to 100         |
      | more than 3 user accounts               |

  Scenario: Email is unique regardless of capitals
    Given an investment for "ani@example.com"
    When another is created for "Ani@Example.com"
    Then it is refused because the email already has an investment
