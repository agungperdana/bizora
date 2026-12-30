Feature: Investment details and lifecycle

  Background:
    Given a user with INVESTMENT_VIEW_ALL is viewing an investment

  Scenario: Details and history
    Then the investment details and searchable money history are shown

  Scenario: Unknown investment
    When an investment that does not exist is opened
    Then "Investment not found" is shown

  Scenario: Add money
    Given the user has INVESTMENT_ADD_MONEY and the investment is open
    When an amount above zero is added
    Then the balance increases and the history records it
    And no real funds are transferred

  Scenario: Withdraw
    Given the user has INVESTMENT_WITHDRAW and the investment is open
    When an amount not above the balance is withdrawn
    Then the balance decreases and the history records it

  Scenario: Withdraw more than the balance
    When more than the balance is withdrawn
    Then "Amount exceeds the investment balance" is shown

  Scenario: Record profit
    Given the user has INVESTMENT_RECORD_PROFIT and the investment is open
    When the business profit is recorded
    Then the investor's share is the profit times the profit sharing percentage
    And it is rounded half up to the currency's decimals
    And the balance does not change

  Scenario: Close
    Given the user has INVESTMENT_CLOSE and the investment is open
    When closing is confirmed
    Then the remaining balance is recorded as withdrawn
    And the status becomes Closed
    And investor-only accounts not used by another open investment are disabled

  Scenario: Balance changes while confirming a close
    When the balance changes before closing is confirmed
    Then "The balance changed. Refresh and confirm again." is shown

  Scenario: Reopen
    Given the user has INVESTMENT_UPDATE and the investment is closed
    When the investment is reopened
    Then it is open with a zero balance
    And its accounts are enabled again

  Scenario: Remove
    Given the user has INVESTMENT_REMOVE and the investment is closed
    When removal is confirmed
    Then the investment, its history and its requests are deleted
    And investor-only accounts not used elsewhere are deleted
    And the investment list is shown

  Scenario: Link a user account
    Given the user has INVESTMENT_MANAGE_ACCOUNTS
    When an account is added in "User accounts"
    Then it is linked and registered if missing

  Scenario Outline: Refused account changes
    When <action>
    Then "<message>" is shown

    Examples:
      | action                               | message                                         |
      | a linked account is added again      | User account is already linked                  |
      | a fourth account is added            | An investor can have at most three user accounts |

  Scenario: The email account cannot be removed
    When "User accounts" is opened
    Then the account named after the investor's email has no "Remove" button
    And it is removed only together with the investment
