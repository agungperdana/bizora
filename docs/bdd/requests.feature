Feature: Manage investor requests

  Background:
    Given a user with INVESTMENT_REQUEST_MANAGE is on the Requests page

  Scenario: Browse requests
    Then requests are shown as folders grouped Waiting (amber), Approved (green) and Rejected (red)
    And they can be searched

  Scenario: Open a request
    When a request is selected
    Then its details are shown on the right
    And a waiting request offers Approve and Reject

  Scenario Outline: Approve a request
    Given a waiting "<request>" request
    And the user also has <permission>
    When it is approved
    Then <result>
    And the request moves to Approved and the menu count drops

    Examples:
      | request   | permission           | result                          |
      | add money | INVESTMENT_ADD_MONEY | the amount is added             |
      | withdraw  | INVESTMENT_WITHDRAW  | the amount is withdrawn         |
      | closing   | INVESTMENT_CLOSE     | the investment is closed        |

  Scenario: Approving a full withdrawal
    Given a waiting withdrawal of the whole balance
    Then the pane says approving also closes the investment
    When it is approved
    Then the investment is closed
    And its investor-only accounts not used elsewhere are disabled

  Scenario: Missing action permission
    Given the user lacks the permission for the requested action
    When the user approves the request
    Then "You don't have permission to do this." is shown

  Scenario: Reject a request
    Given a waiting request
    When it is rejected with an optional reason of up to 500 characters
    Then it moves to Rejected, nothing else changes and the menu count drops

  Scenario: Request already decided
    Given someone else has decided the request
    When the user tries to decide it
    Then "The request was already decided" is shown
