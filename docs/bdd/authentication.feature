Feature: Sign in and sign out

  Scenario: First administrator is created at startup
    Given no administrator exists
    And BIZORA_ADMIN_USERNAME and BIZORA_ADMIN_PASSWORD are set
    When the application starts
    Then an administrator account is created with those credentials

  Scenario: Successful sign in
    Given an active user account
    When the user enters the correct user name and password
    Then the Home page is shown

  Scenario Outline: Refused sign in does not reveal the reason
    Given <situation>
    When the user tries to sign in
    Then the message starting "Couldn't sign in" is shown

    Examples:
      | situation             |
      | a wrong password      |
      | a disabled account    |
      | a locked account      |

  Scenario: Account is locked after repeated failures
    Given an active user account
    When a wrong password is entered 5 times
    Then the account is locked until an administrator unlocks it

  Scenario: Signed-in user opens the sign-in page
    Given a signed-in user
    When the user opens "/login"
    Then the Home page is shown

  Scenario: Sign out
    Given a signed-in user
    When the user chooses "Sign out" in the menu or the user menu
    Then the session ends and the sign-in page is shown

  Scenario: Account changes and existing sessions
    Given a signed-in user
    When the account is disabled or its permissions change
    Then the current session is not ended
    And the change applies from the next sign in
