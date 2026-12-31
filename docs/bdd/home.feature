Feature: Home

  Background:
    Given a signed-in user

  Scenario: Greeting and quick access
    When Home is opened
    Then a greeting matching the time of day is shown
    And quick access offers Sales
    And quick access offers Products only with PRODUCT_VIEW
    And quick access offers Investments only with INVESTMENT_VIEW_ALL

  Scenario: Header actions follow permissions
    Given the user has INVESTMENT_VIEW_ALL
    Then "New investment" is offered with INVESTMENT_CREATE
    And "Add money" is offered with INVESTMENT_ADD_MONEY
    And "Withdraw" is offered with INVESTMENT_WITHDRAW

  Scenario: Money totals per currency
    Given investments in several currencies
    Then "With you now", "Total invested" and "Total withdrawn" are shown for each currency

  Scenario: Recent activity
    Then the 8 latest money movements are listed
    When the user opens one of them
    Then the related investment is shown
