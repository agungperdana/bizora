Feature: Menu and view options

  Scenario: Menu shows only what the user may open
    Given a signed-in user
    Then the menu always offers Home, Sales and Sign out
    And "Products" requires PRODUCT_VIEW
    And "Loans" requires LOAN_VIEW
    And "All investments" requires INVESTMENT_VIEW_ALL
    And "Investor" requires the INVESTOR role
    And "Requests" requires INVESTMENT_REQUEST_MANAGE
    And "Users" requires USER_VIEW
    And "Roles" requires ROLE_VIEW
    And a group without any visible item is hidden

  Scenario: Administrator has every permission but is not an investor
    Given a user with only the ADMIN role
    Then every menu item except "Investor" is shown

  Scenario: Pending request count
    Given 3 requests are waiting for approval
    Then the menu shows "Requests (3)"
    When one request is approved or rejected
    Then the menu shows "Requests (2)"

  Scenario: Selecting a request does not change the count
    Given the menu shows "Requests (3)"
    When a staff member selects a waiting request without deciding it
    Then the menu still shows "Requests (3)"

  Scenario: Choose the default view
    When the user chooses "Small icons", "Large icons" or "Details" as default view in the user menu
    Then switchable folder pages use that view

  Scenario: Small icons are the initial view
    Given the signed-in user has not chosen a default view in this session
    Then folder pages show compact icons with names, captions and status badges
    And quick access and request groups use small icons
    And selecting, opening and filtering items work in each view

  Scenario: Show or hide the details pane
    When the user toggles "Show details pane" in the user menu
    Then the details pane is shown or hidden

  Scenario Outline: Keyboard and mouse shortcuts
    Given a folder page with items
    When the user presses <input>
    Then <result>

    Examples:
      | input                 | result                          |
      | Enter or double-click | the item is opened              |
      | Space or click        | the item is selected            |
      | Esc                   | the selection is cleared        |
      | right-click           | the commands for the item show  |
      | Alt+Left, Right, Up   | the user goes back, forward, up |
