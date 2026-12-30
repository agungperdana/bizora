Feature: Investor page

  Background:
    Given a signed-in user with the INVESTOR role

  Scenario: Only investors can see the page
    Given a user without the INVESTOR role, even an administrator
    Then the Investor page is not available

  Scenario: View own investment
    Given the account is linked to an investment
    Then its details and money history are shown

  Scenario: Several linked investments
    Given the account is linked to more than one investment
    Then the investor can choose which one to view

  Scenario: No linked investment
    Given the account is linked to no investment
    Then "No investment is linked to your account." is shown

  Scenario: Manage own user accounts
    When the investor opens "User accounts"
    Then accounts can be added up to a total of 3
    And the email account cannot be removed
    And removing the investor's own account is refused with "You cannot remove your own account"

  Scenario Outline: Send a request
    Given the investment is open
    When the investor sends a "<request>" request
    Then it appears under "Waiting" in "My requests"
    And nothing changes until staff approve it

    Examples:
      | request   |
      | add money |
      | withdraw  |
      | closing   |

  Scenario: Warning before withdrawing everything
    When the investor asks to withdraw the whole balance
    Then a warning says the whole investment is being withdrawn
    And the request is sent only after pressing send again

  Scenario Outline: Refused request
    When <situation>
    Then "<message>" is shown

    Examples:
      | situation                                 | message                                      |
      | the investment is closed                  | Investment is closed                         |
      | the withdrawal is above the balance       | Amount exceeds the investment balance        |
      | the same kind of request is still waiting | A request like this is already waiting for approval |

  Scenario: Closed investment
    Given the investment is closed
    Then the request actions are disabled

  Scenario: Follow up on requests
    Then "My requests" groups requests into Waiting, Approved and Rejected
    When a request is selected
    Then its details, including any rejection reason, are shown
